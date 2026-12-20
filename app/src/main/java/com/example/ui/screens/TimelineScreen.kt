package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.security.VaultSecurityManager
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

private fun categoryAccentColor(cat: DocumentCategory): Color = when (cat) {
    DocumentCategory.INVOICE -> Color(0xFF0F766E)
    DocumentCategory.CONTRACT -> Color(0xFFB45309)
    DocumentCategory.ID -> Color(0xFF0284C7)
    DocumentCategory.NOTES -> Color(0xFF7C3AED)
    DocumentCategory.REPORT -> Color(0xFF2563EB)
    else -> Color(0xFF475569)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    allDocuments: List<DocumentWithPages>,
    allStatuses: Map<Long, DocumentWorkflowStatus> = emptyMap(),
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit
) {
    BackHandler { onBack() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DocumentCategory.ALL) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val trLocale = remember { Locale("tr", "TR") }
    val monthKeyFmt = remember(trLocale) { SimpleDateFormat("yyyy-MM", trLocale) }
    val monthLabelFmt = remember(trLocale) { SimpleDateFormat("MMMM yyyy", trLocale) }
    val dayFmt = remember(trLocale) { SimpleDateFormat("d MMM", trLocale) }

    val groups = remember(allDocuments, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase(trLocale)
        allDocuments
            .asSequence()
            .filter { selectedCategory == DocumentCategory.ALL || it.document.categoryKey == selectedCategory.key }
            .filter { doc ->
                q.isEmpty() ||
                    doc.document.title.lowercase(trLocale).contains(q) ||
                    doc.document.tags.lowercase(trLocale).contains(q) ||
                    doc.document.receiptMerchant.lowercase(trLocale).contains(q) ||
                    doc.document.extractedText.lowercase(trLocale).contains(q)
            }
            .sortedByDescending { it.document.createdAt }
            .groupBy { monthKeyFmt.format(Date(it.document.createdAt)) }
            .entries
            .sortedByDescending { it.key }
            .map { (key, docs) ->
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
                            text = "${groups.sumOf { it.documents.size }} belge • ${groups.size} ay",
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
                                modifier = Modifier.testTag("timeline_cat_${cat.key.lowercase()}")
                            )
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
                                    modifier = Modifier.testTag("timeline_jump_${group.key}")
                                ) {
                                    Text(
                                        text = "${group.label} (${group.documents.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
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
                                                        color = Color(0xFF0F766E),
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
