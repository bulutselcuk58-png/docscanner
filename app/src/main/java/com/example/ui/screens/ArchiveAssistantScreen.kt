package com.example.ui.screens

import android.content.ClipData
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.TextButton
import com.example.core.safeCopyPlainText
import com.example.data.FolderEntity
import com.example.scanner.ArchiveChatMessage
import com.example.scanner.ArchiveCitation
import com.example.scanner.ArchiveFormWarning
import com.example.scanner.DocumentCategory
import com.example.ui.components.formatArchiveConversationAsMarkdown
import com.example.viewmodel.ArchiveAssistantUiState

private val ArchiveSuggestedQuestions = listOf(
    "Taranan formlardaki eksik alanları listele",
    "Belgeler arasındaki tarih ve vadeleri karşılaştır",
    "Aynı satıcı veya tutar farklılıklarını bul",
    "Bu ayki toplam fatura tutarı nedir?",
    "Yaklaşan sözleşme veya son tarih var mı?",
    "IBAN veya hesap numarası içeren belgeleri bul",
    "Son eklenen belgeleri kısaca özetle"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArchiveAssistantScreen(
    state: ArchiveAssistantUiState,
    folders: List<FolderEntity>,
    onSelectCategory: (DocumentCategory) -> Unit,
    onSelectFolder: (Long?) -> Unit,
    onAskQuestion: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onCopiedNotice: () -> Unit = {},
    onOpenMultiDocBriefing: () -> Unit = {},
    onRefreshFormWarnings: () -> Unit = {},
    onDismissFormWarnings: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var folderMenuExpanded by remember { mutableStateOf(false) }
    var pinnedMessageIds by remember { mutableStateOf(emptySet<String>()) }
    var onlyPinned by remember { mutableStateOf(false) }

    val selectedFolderName = remember(state.selectedFolderId, folders) {
        folders.firstOrNull { it.id == state.selectedFolderId }?.name
    }

    LaunchedEffect(state.messages.size, state.isSending) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    fun submit(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || state.isSending) return
        inputText = ""
        onAskQuestion(cleaned)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("archive_ai_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Tüm Arşiv YZ Asistanı",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.scopedDocCount} / ${state.totalArchiveCount} belge taranıyor",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenMultiDocBriefing,
                        modifier = Modifier.testTag("archive_ai_open_briefing_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Summarize,
                            contentDescription = "Çoklu Belge Brifingi"
                        )
                    }
                    if (state.messages.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val transcript = formatArchiveConversationAsMarkdown(
                                    messages = state.messages,
                                    pinnedIds = pinnedMessageIds,
                                    pinnedOnly = onlyPinned && pinnedMessageIds.isNotEmpty()
                                )
                                if (transcript.isNotBlank()) {
                                    clipboardScope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Arşiv sohbet (Markdown)",
                                            text = transcript,
                                            source = "Arşiv Sohbet Markdown Kopyalama"
                                        )
                                    }
                                    onCopiedNotice()
                                }
                            },
                            modifier = Modifier.testTag("archive_ai_copy_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Sohbeti Markdown olarak kopyala"
                            )
                        }
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("archive_ai_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Sohbeti temizle"
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    if (state.messages.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(ArchiveSuggestedQuestions) { suggestion ->
                                AssistChip(
                                    onClick = { submit(suggestion) },
                                    enabled = !state.isSending && state.scopedDocCount > 0,
                                    label = {
                                        Text(
                                            text = suggestion,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Tüm arşivde bir soru sorun…") },
                            maxLines = 3,
                            shape = RoundedCornerShape(24.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submit(inputText) }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("archive_ai_input")
                        )
                        FilledIconButton(
                            onClick = { submit(inputText) },
                            enabled = inputText.isNotBlank() && !state.isSending && state.scopedDocCount > 0,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("archive_ai_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Soruyu gönder"
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Scope Filter Strip: Categories & optional Folder Picker
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (folders.isNotEmpty()) {
                        item {
                            Box {
                                FilterChip(
                                    selected = state.selectedFolderId != null,
                                    onClick = { folderMenuExpanded = true },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Folder,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = selectedFolderName ?: "Tüm Klasörler",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("archive_ai_folder_filter")
                                )
                                DropdownMenu(
                                    expanded = folderMenuExpanded,
                                    onDismissRequest = { folderMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Tüm Klasörler",
                                                fontWeight = if (state.selectedFolderId == null) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onSelectFolder(null)
                                            folderMenuExpanded = false
                                        }
                                    )
                                    folders.forEach { folder ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = folder.name,
                                                    fontWeight = if (state.selectedFolderId == folder.id) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                onSelectFolder(folder.id)
                                                folderMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.messages.isNotEmpty()) {
                        item {
                            FilterChip(
                                selected = onlyPinned,
                                onClick = { onlyPinned = !onlyPinned },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Sabitli (${pinnedMessageIds.size})",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("archive_ai_pinned_filter")
                            )
                        }
                    }

                    items(DocumentCategory.entries) { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("archive_ai_cat_${cat.key.lowercase()}")
                        )
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (state.isScanningFormWarnings || (!state.formWarningsDismissed && state.formMissingAlerts.isNotEmpty())) {
                ArchiveFormMissingAlertsBanner(
                    isScanning = state.isScanningFormWarnings,
                    scannedFormCount = state.scannedFormCount,
                    alerts = state.formMissingAlerts,
                    onOpenDocument = onOpenDocument,
                    onAskMissingSummary = {
                        submit("Taranan formlardaki eksik alanları belge bazında listele ve tamamlanması gerekenleri özetle.")
                    },
                    onRefresh = onRefreshFormWarnings,
                    onDismiss = onDismissFormWarnings
                )
            }

            if (state.messages.isEmpty()) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Tüm Arşivinize Tek Yerden Sorun",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Yapay zeka seçili kapsamdaki ${state.scopedDocCount} belgenin başlık, etiket ve OCR içeriğini tarayıp kanıtlı Türkçe yanıt üretir ve kaynak belgelere doğrudan bağlantı verir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (state.scopedDocCount == 0) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Seçili kategori veya klasörde belge bulunamadı. Filtreleri genişletip tekrar deneyin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = "Örnek Sorular",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(ArchiveSuggestedQuestions) { suggestion ->
                            Surface(
                                onClick = { submit(suggestion) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("archive_ai_suggestion_${suggestion.hashCode()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val visibleMessages = if (onlyPinned) {
                        state.messages.filter { it.id in pinnedMessageIds }
                    } else {
                        state.messages
                    }
                    items(visibleMessages, key = { it.id }) { msg ->
                        val isPinned = msg.id in pinnedMessageIds
                        ArchiveChatBubble(
                            message = msg,
                            isPinned = isPinned,
                            onTogglePin = {
                                pinnedMessageIds = if (isPinned) {
                                    pinnedMessageIds - msg.id
                                } else {
                                    pinnedMessageIds + msg.id
                                }
                            },
                            onCopy = {
                                clipboardScope.launch {
                                    safeCopyPlainText(context, clipboard, "Yanıt", msg.text, "Arşiv Yanıt Kopyalama")
                                }
                                onCopiedNotice()
                            },
                            onOpenDocument = onOpenDocument
                        )
                    }

                    if (state.isSending) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${state.scopedDocCount} belge taranıyor…",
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchiveChatBubble(
    message: ArchiveChatMessage,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onCopy: () -> Unit,
    onOpenDocument: (Long) -> Unit
) {
    val isUser = message.isUser
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = when {
                isUser -> MaterialTheme.colorScheme.primary
                message.isError -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surface
            },
            border = if (!isUser && !message.isError) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            } else {
                null
            },
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        isUser -> MaterialTheme.colorScheme.onPrimary
                        message.isError -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )

                if (!isUser && !message.isError && message.citations.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Kaynak Belgeler (${message.citations.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            message.citations.forEach { citation ->
                                ArchiveCitationChip(
                                    citation = citation,
                                    onClick = { onOpenDocument(citation.documentId) }
                                )
                            }
                        }
                    }
                }

                if (!isUser && !message.isError) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onTogglePin,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("archive_pin_msg_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (isPinned) "Sabitlemeyi kaldır" else "Yanıtı sabitle",
                                tint = if (isPinned) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Yanıtı kopyala",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveCitationChip(
    citation: ArchiveCitation,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.testTag("archive_citation_${citation.documentId}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.widthIn(max = 220.dp)) {
                Text(
                    text = citation.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (citation.categoryLabel.isNotBlank() || citation.excerpt.isNotBlank()) {
                    Text(
                        text = buildString {
                            if (citation.categoryLabel.isNotBlank()) append(citation.categoryLabel)
                            if (citation.categoryLabel.isNotBlank() && citation.excerpt.isNotBlank()) append(" • ")
                            if (citation.excerpt.isNotBlank()) append(citation.excerpt)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchiveFormMissingAlertsBanner(
    isScanning: Boolean,
    scannedFormCount: Int,
    alerts: List<ArchiveFormWarning>,
    onOpenDocument: (Long) -> Unit,
    onAskMissingSummary: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    var expanded by remember(alerts.size) { mutableStateOf(false) }
    val hasCritical = alerts.any { it.severity == "KRITIK" }
    val containerColor = when {
        hasCritical -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.82f)
        alerts.isNotEmpty() -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.82f)
        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    }
    val contentColor = when {
        hasCritical -> MaterialTheme.colorScheme.onErrorContainer
        alerts.isNotEmpty() -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val borderColor = if (hasCritical) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
    }

    Surface(
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("archive_ai_form_warnings_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isScanning && alerts.isEmpty() -> "$scannedFormCount formda eksik alan taranıyor…"
                            isScanning -> "${alerts.size} formda eksik alan bulundu (YZ doğruluyor…)"
                            else -> "Taranan Formlarda Eksik Alan Uyarısı (${alerts.size})"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    if (alerts.isNotEmpty()) {
                        val previewTitles = alerts.take(2).joinToString(", ") { it.documentTitle }
                        Text(
                            text = if (alerts.size > 2) "$previewTitles +${alerts.size - 2} form" else previewTitles,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (alerts.isNotEmpty()) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.testTag("archive_ai_form_warnings_expand")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Listeyi daralt" else "Eksik formları göster",
                            tint = contentColor
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("archive_ai_form_warnings_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Uyarıyı kapat",
                        tint = contentColor
                    )
                }
            }

            AnimatedVisibility(visible = expanded && alerts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alerts.take(5).forEach { alert ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("archive_form_warning_item_${alert.documentId}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (alert.severity == "KRITIK") {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.tertiary
                                        }
                                    ) {
                                        Text(
                                            text = if (alert.severity == "KRITIK") "KRİTİK" else "EKSİK",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = alert.documentTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { onOpenDocument(alert.documentId) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Belgeyi Aç", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    alert.missingFields.forEach { field ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                        ) {
                                            Text(
                                                text = "Eksik: $field",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                if (alert.summaryNote.isNotBlank()) {
                                    Text(
                                        text = alert.summaryNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onAskMissingSummary,
                            modifier = Modifier.testTag("archive_ai_ask_missing_forms_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Asistana Sor", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = onRefresh,
                            enabled = !isScanning,
                            modifier = Modifier.testTag("archive_ai_refresh_form_warnings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yeniden Tara", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
