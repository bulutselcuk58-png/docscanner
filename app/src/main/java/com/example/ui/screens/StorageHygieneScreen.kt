package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentSizeEntry
import com.example.scanner.DuplicateDocumentGroup
import com.example.scanner.StorageHygieneHelper
import com.example.scanner.StorageHygieneReport
import com.example.scanner.TempCleanupSummary
import com.example.ui.components.HygieneSortOption
import com.example.ui.components.filterAndSortSizeEntries
import com.example.ui.components.filterDuplicateGroups
import com.example.ui.components.formatStorageHygieneReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageHygieneScreen(
    allDocuments: List<DocumentWithPages>,
    cacheBytes: Long,
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onDeleteDocument: (DocumentWithPages) -> Unit,
    onClearCache: () -> Unit,
    onLoadTempSummary: (suspend () -> TempCleanupSummary)? = null,
    onCleanAllTempFiles: ((TempCleanupSummary) -> Unit) -> Unit = { onClearCache() },
    onOpenQuickCommand: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    val report by produceState(initialValue = StorageHygieneReport(), key1 = allDocuments) {
        value = withContext(Dispatchers.IO) {
            StorageHygieneHelper.analyze(allDocuments)
        }
    }

    var tempRefreshKey by remember { mutableIntStateOf(0) }
    val tempSummary by produceState(
        initialValue = TempCleanupSummary(exportBytes = cacheBytes),
        key1 = cacheBytes,
        key2 = tempRefreshKey
    ) {
        value = if (onLoadTempSummary != null) {
            onLoadTempSummary()
        } else {
            TempCleanupSummary(exportBytes = cacheBytes)
        }
    }
    var lastCleanedSummary by remember { mutableStateOf<TempCleanupSummary?>(null) }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Duplicates, 1 = Largest
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(HygieneSortOption.SIZE_DESC) }
    var pendingDeleteDoc by remember { mutableStateOf<DocumentWithPages?>(null) }

    val filteredDuplicateGroups = remember(report.duplicateGroups, searchQuery) {
        filterDuplicateGroups(report.duplicateGroups, searchQuery)
    }
    val filteredSizeEntries = remember(report.largestDocuments, searchQuery, sortOption) {
        filterAndSortSizeEntries(report.largestDocuments, searchQuery, sortOption)
    }
    val reportShareText = remember(report, tempSummary) {
        formatStorageHygieneReport(report, tempSummary)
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
                        modifier = Modifier.testTag("hygiene_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Depolama & Yinelenenler",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Kopya belgeleri ve büyük dosyaları temizle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            safeSharePlainText(
                                context = context,
                                subject = "docscanner Depolama Özeti",
                                text = reportShareText,
                                chooserTitle = "Depolama Özetini Paylaş",
                                source = "Depolama Raporu Paylaşımı"
                            )
                        },
                        modifier = Modifier.testTag("hygiene_topbar_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Depolama özetini paylaş")
                    }
                    IconButton(
                        onClick = onOpenQuickCommand,
                        modifier = Modifier.testTag("hygiene_quick_command_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Hızlı komut ve arama")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Toplam Arşiv Boyutu",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DocumentImageProcessor.formatBytes(report.totalArchiveBytes),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (report.duplicateGroups.isNotEmpty()) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Text(
                                    text = if (report.duplicateGroups.isNotEmpty()) {
                                        "${report.duplicateGroups.size} kopya grup"
                                    } else {
                                        "Temiz"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (report.duplicateGroups.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (report.totalPotentialSavingsBytes > 0L) {
                            Text(
                                text = "Yinelenen kopyalar silinirse yaklaşık ${DocumentImageProcessor.formatBytes(report.totalPotentialSavingsBytes)} yer açılabilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val totalFootprint = (report.totalArchiveBytes + tempSummary.totalBytes).coerceAtLeast(1L)
                        val archiveShare = (report.totalArchiveBytes.toFloat() / totalFootprint.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Arşiv: %${(archiveShare * 100).toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Geçici: %${100 - (archiveShare * 100).toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { archiveShare },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Depolama Raporu",
                                            text = reportShareText,
                                            source = "Depolama Raporu Kopyalama",
                                            onSuccess = {
                                                Toast.makeText(context, "Depolama raporu kopyalandı", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("hygiene_copy_report_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Raporu Kopyala")
                            }
                            OutlinedButton(
                                onClick = {
                                    safeSharePlainText(
                                        context = context,
                                        subject = "docscanner Depolama Özeti",
                                        text = reportShareText,
                                        chooserTitle = "Depolama Özetini Paylaş",
                                        source = "Depolama Raporu Paylaşımı"
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("hygiene_share_report_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paylaş")
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Geçici Dosya Özeti",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val totalTempText = if (tempSummary.totalFileCount > 0) {
                                        "${tempSummary.totalFileCount} dosya • ${DocumentImageProcessor.formatBytes(tempSummary.totalBytes)}"
                                    } else {
                                        DocumentImageProcessor.formatBytes(tempSummary.totalBytes)
                                    }
                                    Text(
                                        text = totalTempText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        onCleanAllTempFiles { summary ->
                                            lastCleanedSummary = summary
                                            tempRefreshKey++
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("hygiene_clear_cache_button")
                                ) {
                                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Temizle")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "PDF / Çıktı",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = DocumentImageProcessor.formatBytes(tempSummary.exportBytes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "Geçici Tarama",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = DocumentImageProcessor.formatBytes(tempSummary.tempBytes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "Artık Dosya",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = DocumentImageProcessor.formatBytes(tempSummary.orphanBytes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            lastCleanedSummary?.let { cleaned ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hygiene_cleanup_summary_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (cleaned.totalFileCount > 0) {
                                                "${cleaned.totalFileCount} geçici dosya temizlendi • ${DocumentImageProcessor.formatBytes(cleaned.totalBytes)} yer açıldı"
                                            } else {
                                                "Tüm geçici alanlar zaten temiz."
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Belgelerde ara…", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("hygiene_search_clear")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hygiene_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        leadingIcon = {
                            Icon(Icons.Rounded.FileCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text("Yinelenenler (${filteredDuplicateGroups.size})") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hygiene_tab_duplicates")
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        leadingIcon = {
                            Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text("Büyük Dosyalar (${filteredSizeEntries.size})") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hygiene_tab_largest")
                    )
                }
            }

            if (activeTab == 0) {
                if (filteredDuplicateGroups.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "Aramayla eşleşen kopya grup yok" else "Yinelenen belge bulunamadı",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "Arama terimini temizleyip tekrar deneyebilirsiniz." else "Arşiviniz düzenli görünüyor.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (searchQuery.isNotBlank()) {
                                    TextButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("hygiene_reset_filters_button")
                                    ) {
                                        Text("Temizle")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredDuplicateGroups, key = { it.id }) { group ->
                        DuplicateGroupCard(
                            group = group,
                            onOpenDocument = onOpenDocument,
                            onDeleteRequest = { pendingDeleteDoc = it }
                        )
                    }
                }
            } else {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HygieneSortOption.entries) { option ->
                            FilterChip(
                                selected = sortOption == option,
                                onClick = { sortOption = option },
                                label = { Text(option.label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hygiene_sort_${option.name.lowercase()}")
                            )
                        }
                    }
                }
                val maxBytes = filteredSizeEntries.maxOfOrNull { it.totalBytes }?.coerceAtLeast(1L) ?: 1L
                if (filteredSizeEntries.isEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "Aramayla eşleşen belge bulunamadı." else "Henüz taranmış belge bulunmuyor.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (searchQuery.isNotBlank()) {
                                TextButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("hygiene_reset_filters_button")
                                ) {
                                    Text("Temizle")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredSizeEntries, key = { it.docWithPages.document.id }) { entry ->
                        LargestDocCard(
                            entry = entry,
                            maxBytes = maxBytes,
                            onOpen = { onOpenDocument(entry.docWithPages.document.id) },
                            onDeleteRequest = { pendingDeleteDoc = entry.docWithPages }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteDoc?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDoc = null },
            title = { Text("Belgeyi çöp kutusuna taşı?") },
            text = { Text("\"${target.document.title}\" çöp kutusuna taşınacak ve 30 gün boyunca geri yüklenebilir.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDocument(target)
                        pendingDeleteDoc = null
                    },
                    modifier = Modifier.testTag("hygiene_confirm_delete_button")
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDoc = null }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateDocumentGroup,
    onOpenDocument: (Long) -> Unit,
    onDeleteRequest: (DocumentWithPages) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("tr-TR")) }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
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
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = group.reason,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "+${DocumentImageProcessor.formatBytes(group.potentialSavingsBytes)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            group.documents.forEachIndexed { idx, entry ->
                val doc = entry.docWithPages
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable { onOpenDocument(doc.document.id) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DocThumb(path = doc.coverPath, title = doc.document.title)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.document.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entry.pageCount} sayfa • ${DocumentImageProcessor.formatBytes(entry.totalBytes)} • ${dateFmt.format(Date(doc.document.updatedAt))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (idx == 0) {
                            Text(
                                text = "En güncel kopya",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(onClick = { onDeleteRequest(doc) }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Sil",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LargestDocCard(
    entry: DocumentSizeEntry,
    maxBytes: Long,
    onOpen: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val doc = entry.docWithPages
    val ratio = (entry.totalBytes.toFloat() / maxBytes.toFloat()).coerceIn(0.03f, 1f)
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DocThumb(path = doc.coverPath, title = doc.document.title)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = doc.document.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.pageCount} sayfa • ${DocumentImageProcessor.formatBytes(entry.totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
            IconButton(onClick = onDeleteRequest) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Sil",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun DocThumb(path: String?, title: String) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (!path.isNullOrBlank() && File(path).exists()) {
            AsyncImage(
                model = File(path),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Rounded.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
