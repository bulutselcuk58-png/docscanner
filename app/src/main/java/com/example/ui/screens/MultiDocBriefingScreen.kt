package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.safeCopyPlainText
import com.example.data.DocumentWithPages
import com.example.scanner.BatchSecureArchivePdfConfig
import com.example.scanner.DocumentCategory
import com.example.ui.components.BatchSecureArchivePdfDialog
import com.example.ui.components.formatBriefingSummaryAndActions
import com.example.ui.components.matchesBriefingDocSearch
import com.example.viewmodel.MultiDocBriefingUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiDocBriefingScreen(
    allDocuments: List<DocumentWithPages>,
    state: MultiDocBriefingUiState,
    onBack: () -> Unit,
    onToggleDocument: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onFocusNoteChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onBuildExportText: () -> String,
    onShareTxt: () -> Unit,
    onOpenArchiveAssistant: () -> Unit = {},
    onShareSecureArchivePdf: (List<DocumentWithPages>, BatchSecureArchivePdfConfig) -> Unit = { _, _ -> },
    onSaveSecureArchivePdfToUri: (Uri, List<DocumentWithPages>, BatchSecureArchivePdfConfig) -> Unit = { _, _, _ -> }
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var showSecurePdfDialog by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    val selectedDocs = remember(allDocuments, state.selectedDocIds) {
        allDocuments.filter { it.document.id in state.selectedDocIds }
    }
    val focusPresets = remember {
        listOf(
            "Maliyet & Tutar" to "Toplam maliyet, KDV ve ödeme tutarlarını karşılaştır",
            "Tarih & Vade" to "Son tarih, vade ve yenileme günlerini sırala",
            "Çelişki & Risk" to "Belgeler arasındaki çelişen maddeleri ve riskleri bul",
            "Aksiyon Özeti" to "Yönetici özeti ve yapılması gereken adımları çıkar"
        )
    }

    val filteredDocs = remember(allDocuments, searchQuery) {
        if (searchQuery.isBlank()) allDocuments
        else allDocuments.filter {
            matchesBriefingDocSearch(
                title = it.document.title,
                categoryLabel = DocumentCategory.fromKey(it.document.categoryKey).label,
                query = searchQuery
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Çoklu Belge Yönetici Brifingi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.selectedDocIds.size} / 6 belge seçili (en az 2)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("briefing_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenArchiveAssistant,
                        modifier = Modifier.testTag("briefing_open_assistant_action")
                    ) {
                        Icon(Icons.Rounded.Forum, contentDescription = "Arşiv Asistanına Git")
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Karşılaştırılacak Belgeler (${state.selectedDocIds.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (state.selectedDocIds.isNotEmpty()) {
                                    TextButton(
                                        onClick = onClearSelection,
                                        modifier = Modifier.testTag("briefing_clear_selection")
                                    ) {
                                        Text("Seçimi Temizle")
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(focusPresets) { (chipLabel, promptText) ->
                                    AssistChip(
                                        onClick = { onFocusNoteChange(promptText) },
                                        label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = state.focusNote,
                                onValueChange = onFocusNoteChange,
                                label = { Text("Brifing odağı veya soru (isteğe bağlı)") },
                                placeholder = { Text("Örn: Toplam maliyet, çelişen maddeler ve son tarihler…") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("briefing_focus_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onGenerate,
                                    enabled = state.selectedDocIds.size >= 2 && !state.isLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("briefing_generate_button")
                                ) {
                                    if (state.isLoading) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Analiz Ediliyor…", maxLines = 1)
                                    } else {
                                        Icon(
                                            imageVector = if (state.result == null) Icons.Rounded.AutoAwesome else Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (state.result == null) "Brifing Üret" else "Yenile",
                                            maxLines = 1
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { showSecurePdfDialog = true },
                                    enabled = selectedDocs.isNotEmpty(),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("briefing_secure_pdf_button")
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Arşiv PDF", maxLines = 1)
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
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(
                                        text = state.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (state.selectedDocIds.size >= 2) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        OutlinedButton(
                                            onClick = onGenerate,
                                            enabled = !state.isLoading,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("briefing_retry_button")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Tekrar Dene")
                                        }
                                    }
                                }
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
                            modifier = Modifier.testTag("briefing_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Summarize, contentDescription = null, tint = accent)
                                    Text(
                                        text = res.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = res.executiveSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val text = onBuildExportText()
                                            scope.launch {
                                                safeCopyPlainText(
                                                    context = context,
                                                    clipboard = clipboard,
                                                    label = "Yönetici Brifingi",
                                                    text = text,
                                                    source = "Yönetici Brifingi Kopyalama",
                                                    onSuccess = {
                                                        Toast.makeText(context, "Brifing kopyalandı", Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("briefing_copy_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Kopyala", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = onShareTxt,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("briefing_share_txt_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Metin Paylaş", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val summaryText = formatBriefingSummaryAndActions(
                                            title = res.title,
                                            executiveSummary = res.executiveSummary,
                                            actionPlan = res.actionPlan
                                        )
                                        if (summaryText.isNotBlank()) {
                                            scope.launch {
                                                safeCopyPlainText(
                                                    context = context,
                                                    clipboard = clipboard,
                                                    label = "Özet ve Aksiyonlar",
                                                    text = summaryText,
                                                    source = "Yönetici Brifingi Özet Kopyalama",
                                                    onSuccess = {
                                                        Toast.makeText(context, "Özet ve aksiyonlar kopyalandı", Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("briefing_copy_summary_actions_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Özet & Aksiyonları Kopyala", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    if (res.commonThemes.isNotEmpty()) {
                        item {
                            BriefingBulletCard(
                                title = "Ortak Bulgular & Ana Temalar",
                                icon = Icons.Rounded.Lightbulb,
                                tint = MaterialTheme.colorScheme.primary,
                                items = res.commonThemes
                            )
                        }
                    }

                    if (res.discrepanciesAndRisks.isNotEmpty()) {
                        item {
                            BriefingBulletCard(
                                title = "Çelişkiler, Eksikler & Riskler",
                                icon = Icons.Rounded.WarningAmber,
                                tint = MaterialTheme.colorScheme.tertiary,
                                items = res.discrepanciesAndRisks
                            )
                        }
                    }

                    if (res.documentHighlights.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Description, contentDescription = null, tint = accent)
                                        Text(
                                            text = "Belge Bazlı Öne Çıkanlar",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    res.documentHighlights.forEach { hl ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = hl.documentTitle,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent
                                                )
                                                Text(
                                                    text = hl.keyTakeaway,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (res.actionPlan.isNotEmpty()) {
                        item {
                            BriefingBulletCard(
                                title = "Önerilen Aksiyon Planı",
                                icon = Icons.AutoMirrored.Rounded.FactCheck,
                                tint = MaterialTheme.colorScheme.secondary,
                                items = res.actionPlan
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Belge ara ve seç (en fazla 6 belge)…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("briefing_search_input")
                    )
                }

                items(filteredDocs, key = { "brf_${it.document.id}" }) { doc ->
                    val isSelected = doc.document.id in state.selectedDocIds
                    Surface(
                        onClick = { onToggleDocument(doc.document.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("briefing_doc_item_${doc.document.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (isSelected) "Seçili" else "Seçilmedi",
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.document.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${DocumentCategory.fromKey(doc.document.categoryKey).label} • ${doc.pages.size} sayfa" +
                                        if (doc.document.extractedText.isNotBlank()) " • OCR hazır" else "",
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

    if (showSecurePdfDialog && selectedDocs.isNotEmpty()) {
        BatchSecureArchivePdfDialog(
            selectedDocCount = selectedDocs.size,
            initialTitle = state.result?.title?.ifBlank { "Çoklu Belge Arşivi" } ?: "Çoklu Belge Arşivi",
            onDismiss = { showSecurePdfDialog = false },
            onSharePdf = { cfg -> onShareSecureArchivePdf(selectedDocs, cfg) },
            onSavePdfToUri = { uri, cfg -> onSaveSecureArchivePdfToUri(uri, selectedDocs, cfg) }
        )
    }
}

@Composable
private fun BriefingBulletCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    items: List<String>
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items.forEach { line ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("•", fontWeight = FontWeight.Bold, color = tint)
                    Text(line, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
