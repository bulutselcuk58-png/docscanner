package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.core.safeSharePlainText
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.security.VaultSecurityManager
import com.example.ui.components.TimelineSortOrder
import com.example.ui.components.formatTimelinePeriodSummary
import com.example.ui.components.matchesTimelineQuery
import com.example.ui.components.sortTimelineDocuments
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class TimelineMonthGroup(
    val key: String,
    val label: String,
    val documents: List<DocumentWithPages>,
    val totalPages: Int
)

@Composable
private fun categoryAccentColor(cat: DocumentCategory): Color = when (cat) {
    DocumentCategory.INVOICE -> MaterialTheme.colorScheme.primary
    DocumentCategory.CONTRACT -> MaterialTheme.colorScheme.tertiary
    DocumentCategory.ID -> MaterialTheme.colorScheme.secondary
    DocumentCategory.NOTES -> MaterialTheme.colorScheme.onPrimaryContainer
    DocumentCategory.REPORT -> MaterialTheme.colorScheme.onSecondaryContainer
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    allDocuments: List<DocumentWithPages>,
    allStatuses: Map<Long, DocumentWorkflowStatus> = emptyMap(),
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onOpenQuickCommand: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DocumentCategory.ALL) }
    var sortOrder by remember { mutableStateOf(TimelineSortOrder.NEWEST) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val monthKeyFmt = remember(trLocale) { SimpleDateFormat("yyyy-MM", trLocale) }
    val monthLabelFmt = remember(trLocale) { SimpleDateFormat("MMMM yyyy", trLocale) }
    val dayFmt = remember(trLocale) { SimpleDateFormat("d MMM", trLocale) }

    val groups = remember(allDocuments, searchQuery, selectedCategory, sortOrder) {
        val filtered = allDocuments.filter { doc ->
            val catOk = selectedCategory == DocumentCategory.ALL || doc.document.categoryKey == selectedCategory.key
            val queryOk = matchesTimelineQuery(
                title = doc.document.title,
                tags = doc.document.tags,
                merchant = doc.document.receiptMerchant,
                extractedText = doc.document.extractedText,
                query = searchQuery
            )
            catOk && queryOk
        }
        val sortedDocs = sortTimelineDocuments(filtered, sortOrder)
        val groupedEntries = sortedDocs.groupBy { monthKeyFmt.format(Date(it.document.createdAt)) }.entries
        val orderedEntries = when (sortOrder) {
            TimelineSortOrder.NEWEST -> groupedEntries.sortedByDescending { it.key }
            TimelineSortOrder.OLDEST -> groupedEntries.sortedBy { it.key }
        }
        orderedEntries.map { (key, docs) ->
            val sampleDate = Date(docs.first().document.createdAt)
            val label = monthLabelFmt.format(sampleDate).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(trLocale) else it.toString()
            }
            TimelineMonthGroup(
                key = key,
                label = label,
                documents = docs,
                totalPages = docs.sumOf { it.pages.size }
            )
        }
    }

    val totalDocs = groups.sumOf { it.documents.size }
    val totalPages = groups.sumOf { it.totalPages }
    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedCategory != DocumentCategory.ALL ||
        sortOrder != TimelineSortOrder.NEWEST

    val headerIndexByMonthKey = remember(groups) {
        val map = mutableMapOf<String, Int>()
        var cursor = 0
        groups.forEach { g ->
            map[g.key] = cursor
            cursor += 1 + g.documents.size
        }
        map
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Zaman Çizelgesi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "$totalDocs belge • ${groups.size} ay • ${sortOrder.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("timeline_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val summary = formatTimelinePeriodSummary(
                                totalDocs = totalDocs,
                                totalPages = totalPages,
                                monthCount = groups.size,
                                monthLabels = groups.map { "${it.label} (${it.documents.size})" },
                                sortOrder = sortOrder
                            )
                            scope.launch {
                                safeCopyPlainText(
                                    context = context,
                                    clipboard = clipboard,
                                    label = "Dönem Özeti",
                                    text = summary,
                                    source = "Zaman Çizelgesi Özet Kopyalama",
                                    onSuccess = {
                                        Toast.makeText(context, "Dönem özeti kopyalandı", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        },
                        enabled = totalDocs > 0,
                        modifier = Modifier.testTag("timeline_copy_summary_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Dönem özetini kopyala")
                    }
                    IconButton(
                        onClick = {
                            val summary = formatTimelinePeriodSummary(
                                totalDocs = totalDocs,
                                totalPages = totalPages,
                                monthCount = groups.size,
                                monthLabels = groups.map { "${it.label} (${it.documents.size})" },
                                sortOrder = sortOrder
                            )
                            safeSharePlainText(
                                context = context,
                                subject = "docscanner Dönem Özeti",
                                text = summary,
                                chooserTitle = "Dönem Özetini Paylaş",
                                source = "Zaman Çizelgesi Özet Paylaşımı"
                            )
                        },
                        enabled = totalDocs > 0,
                        modifier = Modifier.testTag("timeline_share_summary_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Dönem özetini paylaş")
                    }
                    IconButton(
                        onClick = onOpenQuickCommand,
                        modifier = Modifier.testTag("timeline_quick_command_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Hızlı komut ve arama")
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Search + category chips
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Zaman çizelgesinde ara…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("timeline_search_clear")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timeline_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DocumentCategory.entries, key = { it.key }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("timeline_cat_${cat.key.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilterChip(
                            selected = sortOrder == TimelineSortOrder.OLDEST,
                            onClick = {
                                sortOrder = if (sortOrder == TimelineSortOrder.NEWEST) {
                                    TimelineSortOrder.OLDEST
                                } else {
                                    TimelineSortOrder.NEWEST
                                }
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("Sıralama: ${sortOrder.label}") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("timeline_sort_toggle")
                        )
                        if (hasActiveFilters) {
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = DocumentCategory.ALL
                                    sortOrder = TimelineSortOrder.NEWEST
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("timeline_reset_filters_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sıfırla")
                            }
                        }
                    }

                    if (groups.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(groups, key = { "jump_${it.key}" }) { group ->
                                Surface(
                                    onClick = {
                                        val target = headerIndexByMonthKey[group.key] ?: 0
                                        scope.launch { listState.animateScrollToItem(target) }
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("timeline_jump_${group.key}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "${group.label} (${group.documents.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (groups.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Bu filtreyle eşleşen belge yok",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (hasActiveFilters) {
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedCategory = DocumentCategory.ALL
                                        sortOrder = TimelineSortOrder.NEWEST
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("timeline_empty_reset_filters_button")
                                ) {
                                    Text("Filtreleri Sıfırla")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        groups.forEach { group ->
                            item(key = "header_${group.key}") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = group.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${group.documents.size} belge • ${group.totalPages} sayfa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }

                            items(group.documents, key = { "doc_${it.document.id}" }) { docWithPages ->
                                val doc = docWithPages.document
                                val cat = DocumentCategory.fromKey(doc.categoryKey)
                                val accent = categoryAccentColor(cat)
                                val dayLabel = dayFmt.format(Date(doc.createdAt))
                                val context = LocalContext.current
                                val thumbPath by produceState<String?>(initialValue = null, docWithPages.coverPath) {
                                    value = docWithPages.coverPath?.let { path ->
                                        withContext(Dispatchers.IO) {
                                            VaultSecurityManager.resolveReadablePath(context, path)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Date column + timeline dot
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(50.dp)
                                    ) {
                                        Text(
                                            text = dayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Surface(
                                        onClick = { onOpenDocument(doc.id) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("timeline_doc_card_${doc.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (thumbPath != null) {
                                                AsyncImage(
                                                    model = File(thumbPath!!),
                                                    contentDescription = doc.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(width = 44.dp, height = 56.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 44.dp, height = 56.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(accent.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = accent)
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = doc.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = cat.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = accent,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "• ${docWithPages.pages.size} sayfa",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    val docStatus = allStatuses[doc.id] ?: DocumentWorkflowStatus.NONE
                                                    if (docStatus != DocumentWorkflowStatus.NONE) {
                                                        val stColor = Color(docStatus.colorArgb)
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = stColor.copy(alpha = 0.14f)
                                                        ) {
                                                            Text(
                                                                text = docStatus.label,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = stColor,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (doc.receiptTotal.isNotBlank()) {
                                                    Text(
                                                        text = "${doc.receiptMerchant.ifBlank { "Tutar" }}: ${doc.receiptTotal} ${doc.receiptCurrency}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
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
            }
        }
    }
}
