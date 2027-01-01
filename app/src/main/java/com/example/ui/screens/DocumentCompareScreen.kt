package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.data.DocumentWithPages
import com.example.scanner.DiffChangeType
import com.example.scanner.DiffImportance
import com.example.scanner.DocumentDiffItem
import com.example.ui.components.DocumentCompareChecklistBar
import com.example.ui.components.diffItemStableKey
import com.example.ui.components.filterDocumentDiffs
import com.example.ui.components.formatDocumentDiffsAsMarkdown
import com.example.ui.components.formatFilteredDiffsForCopy
import com.example.viewmodel.DocumentCompareUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentCompareScreen(
    state: DocumentCompareUiState,
    allDocuments: List<DocumentWithPages>,
    onBack: () -> Unit,
    onSelectDocA: (DocumentWithPages) -> Unit,
    onSelectDocB: (DocumentWithPages) -> Unit,
    onPickGalleryA: (Uri) -> Unit,
    onPickGalleryB: (Uri) -> Unit,
    onSwapDocuments: () -> Unit,
    onCompare: () -> Unit,
    onBuildReportText: () -> String,
    onShareReport: () -> Unit,
    onOpenContractAnalysis: () -> Unit = {},
    onExportDiffPdf: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()

    var pickerSlot by remember { mutableStateOf<String?>(null) }
    var activeFilter by remember { mutableStateOf<DiffChangeType?>(null) }
    var activeImportance by remember { mutableStateOf<DiffImportance?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var reviewedDiffKeys by remember(state.result) { mutableStateOf(emptySet<String>()) }
    var onlyUnreviewed by remember(state.result) { mutableStateOf(false) }

    val galleryLauncherA = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickGalleryA(uri) }

    val galleryLauncherB = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickGalleryB(uri) }

    val changes = state.result?.changes.orEmpty()
    val reviewedCount = remember(changes, reviewedDiffKeys) {
        changes.count { diffItemStableKey(it) in reviewedDiffKeys }
    }
    val filteredChanges = remember(changes, activeFilter, activeImportance, searchQuery, reviewedDiffKeys, onlyUnreviewed) {
        val base = filterDocumentDiffs(
            changes = changes,
            activeFilter = activeFilter,
            activeImportance = activeImportance,
            query = searchQuery
        )
        if (onlyUnreviewed) base.filter { diffItemStableKey(it) !in reviewedDiffKeys } else base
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
                        modifier = Modifier.testTag("compare_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Belge Karşılaştırma",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Farkları önem derecesine göre incele",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenContractAnalysis,
                        modifier = Modifier.testTag("compare_open_contract_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = "Sözleşme Risk Analizi",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (state.result != null) {
                        IconButton(
                            onClick = {
                                val text = onBuildReportText()
                                if (text.isNotBlank()) {
                                    clipboardScope.launch {
                                        safeCopyPlainText(context, clipboard, "Karşılaştırma raporu", text, "Belge Karşılaştırma Kopyalama")
                                    }
                                    Toast.makeText(context, "Karşılaştırma raporu kopyalandı", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("compare_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Raporu kopyala")
                        }
                        IconButton(
                            onClick = onExportDiffPdf,
                            modifier = Modifier.testTag("compare_export_pdf_button")
                        ) {
                            Icon(
                                Icons.Rounded.PictureAsPdf,
                                contentDescription = "Renkli fark PDF raporu",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onShareReport,
                            modifier = Modifier.testTag("compare_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Raporu paylaş")
                        }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompareSlotCard(
                        badge = "BELGE A • ESKİ",
                        title = state.docATitle,
                        previewPath = state.docAPreviewPath,
                        hasSelection = state.hasDocA,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        onPickSaved = { pickerSlot = "A" },
                        onPickGallery = {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = galleryLauncherA,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Belge Karşılaştırma A Görsel Seç"
                            )
                        },
                        savedTag = "compare_pick_saved_a",
                        galleryTag = "compare_pick_gallery_a",
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = onSwapDocuments,
                        enabled = state.hasDocA || state.hasDocB,
                        modifier = Modifier.testTag("compare_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Belgeleri değiştir",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    CompareSlotCard(
                        badge = "BELGE B • YENİ",
                        title = state.docBTitle,
                        previewPath = state.docBPreviewPath,
                        hasSelection = state.hasDocB,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onPickSaved = { pickerSlot = "B" },
                        onPickGallery = {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = galleryLauncherB,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                source = "Belge Karşılaştırma B Görsel Seç"
                            )
                        },
                        savedTag = "compare_pick_saved_b",
                        galleryTag = "compare_pick_gallery_b",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        activeFilter = null
                        activeImportance = null
                        searchQuery = ""
                        onCompare()
                    },
                    enabled = state.hasDocA && state.hasDocB && !state.isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("compare_run_button")
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Farklar analiz ediliyor…")
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Farkları Karşılaştır", fontWeight = FontWeight.Bold)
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
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.hasDocA && state.hasDocB && !state.isLoading) {
                                TextButton(
                                    onClick = onCompare,
                                    modifier = Modifier.testTag("compare_retry_button")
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

            state.result?.let { result ->
                item {
                    val scoreColor = when {
                        result.similarityScore >= 85 -> MaterialTheme.colorScheme.primary
                        result.similarityScore >= 55 -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.error
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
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
                                Text(
                                    text = "Benzerlik Oranı",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = scoreColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "%${result.similarityScore}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = scoreColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (result.similarityScore / 100f).coerceIn(0f, 1f) },
                                color = scoreColor,
                                trackColor = scoreColor.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            if (result.summary.isNotBlank()) {
                                Text(
                                    text = result.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (result.riskAssessment.isNotBlank()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = result.riskAssessment,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Importance Filter Row
                if (changes.isNotEmpty()) {
                    item {
                        val highCount = changes.count { it.importance == DiffImportance.HIGH }
                        val medCount = changes.count { it.importance == DiffImportance.MEDIUM }
                        val lowCount = changes.count { it.importance == DiffImportance.LOW }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Önem Derecesi",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = activeImportance == null,
                                        onClick = { activeImportance = null },
                                        label = { Text("Tümü (${changes.size})") },
                                        modifier = Modifier.testTag("compare_imp_all")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = activeImportance == DiffImportance.HIGH,
                                        onClick = { activeImportance = if (activeImportance == DiffImportance.HIGH) null else DiffImportance.HIGH },
                                        label = { Text("Kritik ($highCount)") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                                        ),
                                        modifier = Modifier.testTag("compare_imp_high")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = activeImportance == DiffImportance.MEDIUM,
                                        onClick = { activeImportance = if (activeImportance == DiffImportance.MEDIUM) null else DiffImportance.MEDIUM },
                                        label = { Text("Orta ($medCount)") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        ),
                                        modifier = Modifier.testTag("compare_imp_medium")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = activeImportance == DiffImportance.LOW,
                                        onClick = { activeImportance = if (activeImportance == DiffImportance.LOW) null else DiffImportance.LOW },
                                        label = { Text("Düşük ($lowCount)") },
                                        modifier = Modifier.testTag("compare_imp_low")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        DocumentCompareChecklistBar(
                            totalCount = changes.size,
                            reviewedCount = reviewedCount,
                            onlyUnreviewedActive = onlyUnreviewed,
                            onToggleOnlyUnreviewed = { onlyUnreviewed = !onlyUnreviewed },
                            onCopyMarkdown = {
                                val md = formatDocumentDiffsAsMarkdown(
                                    docATitle = state.docATitle,
                                    docBTitle = state.docBTitle,
                                    changes = changes,
                                    reviewedKeys = reviewedDiffKeys
                                )
                                clipboardScope.launch {
                                    safeCopyPlainText(
                                        context = context,
                                        clipboard = clipboard,
                                        label = "Karşılaştırma Markdown",
                                        text = md,
                                        source = "Belge Karşılaştırma Markdown Kopyalama"
                                    )
                                }
                                Toast.makeText(context, "Markdown kontrol listesi kopyalandı", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    // Change Type Filter Row
                    item {
                        val modCount = changes.count { it.changeType == DiffChangeType.MODIFIED }
                        val addCount = changes.count { it.changeType == DiffChangeType.ADDED }
                        val remCount = changes.count { it.changeType == DiffChangeType.REMOVED }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = activeFilter == null,
                                    onClick = { activeFilter = null },
                                    label = { Text("Tüm Türler") },
                                    modifier = Modifier.testTag("compare_filter_all")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = activeFilter == DiffChangeType.MODIFIED,
                                    onClick = { activeFilter = if (activeFilter == DiffChangeType.MODIFIED) null else DiffChangeType.MODIFIED },
                                    label = { Text("Değişen ($modCount)") },
                                    modifier = Modifier.testTag("compare_filter_modified")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = activeFilter == DiffChangeType.ADDED,
                                    onClick = { activeFilter = if (activeFilter == DiffChangeType.ADDED) null else DiffChangeType.ADDED },
                                    label = { Text("Eklenen ($addCount)") },
                                    modifier = Modifier.testTag("compare_filter_added")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = activeFilter == DiffChangeType.REMOVED,
                                    onClick = { activeFilter = if (activeFilter == DiffChangeType.REMOVED) null else DiffChangeType.REMOVED },
                                    label = { Text("Silinen ($remCount)") },
                                    modifier = Modifier.testTag("compare_filter_removed")
                                )
                            }
                        }
                    }

                    if (changes.size >= 3) {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Farklarda ara (fiyat, fesih, süre…)") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.testTag("compare_search_clear_button")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("compare_diff_search_input")
                            )
                        }
                    }

                    if (filteredChanges.isNotEmpty()) {
                        item {
                            val filterSummary = buildList {
                                activeImportance?.let { add(it.name) }
                                activeFilter?.let { add(it.name) }
                                if (searchQuery.isNotBlank()) add("\"${searchQuery.trim()}\"")
                            }.joinToString(" • ")
                            val hasFilters = activeFilter != null || activeImportance != null || searchQuery.isNotBlank()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (hasFilters) {
                                        "Gösterilen: ${filteredChanges.size} / ${changes.size} fark"
                                    } else {
                                        "Toplam ${changes.size} fark"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        val formatted = formatFilteredDiffsForCopy(
                                            docATitle = state.docATitle,
                                            docBTitle = state.docBTitle,
                                            changes = filteredChanges,
                                            filterLabel = filterSummary
                                        )
                                        if (formatted.isNotBlank()) {
                                            clipboardScope.launch {
                                                safeCopyPlainText(
                                                    context = context,
                                                    clipboard = clipboard,
                                                    label = "Filtrelenmiş farklar",
                                                    text = formatted,
                                                    source = "Belge Karşılaştırma Filtreli Kopyalama"
                                                )
                                            }
                                            Toast.makeText(
                                                context,
                                                "${filteredChanges.size} fark panoya kopyalandı",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("compare_copy_filtered_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (hasFilters) "Filtreli Kopyala (${filteredChanges.size})" else "Farkları Kopyala",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredChanges.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (changes.isEmpty()) {
                                        "İki belge arasında önemli bir madde farkı tespit edilmedi."
                                    } else {
                                        "Seçili filtre veya arama ölçütüne uygun değişiklik bulunamadı."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (changes.isNotEmpty() && (activeFilter != null || activeImportance != null || searchQuery.isNotBlank() || onlyUnreviewed)) {
                                    TextButton(
                                        onClick = {
                                            activeFilter = null
                                            activeImportance = null
                                            searchQuery = ""
                                            onlyUnreviewed = false
                                        }
                                    ) {
                                        Text("Filtreleri Temizle")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredChanges) { item ->
                        val itemKey = diffItemStableKey(item)
                        val isReviewed = itemKey in reviewedDiffKeys
                        DiffItemCard(
                            item = item,
                            isReviewed = isReviewed,
                            onToggleReviewed = {
                                reviewedDiffKeys = if (isReviewed) {
                                    reviewedDiffKeys - itemKey
                                } else {
                                    reviewedDiffKeys + itemKey
                                }
                            },
                            checkboxTag = "compare_diff_reviewed_${changes.indexOf(item)}"
                        )
                    }
                }
            }
        }
    }

    pickerSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { pickerSlot = null },
            title = {
                Text(if (slot == "A") "Belge A (Eski) Seç" else "Belge B (Yeni) Seç")
            },
            text = {
                if (allDocuments.isEmpty()) {
                    Text("Henüz kayıtlı belge bulunmuyor. Galeri butonunu kullanabilirsiniz.")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(allDocuments, key = { it.document.id }) { doc ->
                            Surface(
                                onClick = {
                                    if (slot == "A") onSelectDocA(doc) else onSelectDocB(doc)
                                    pickerSlot = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = doc.document.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${doc.pages.size} sayfa",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickerSlot = null }) { Text("Kapat") }
            }
        )
    }
}

@Composable
private fun CompareSlotCard(
    badge: String,
    title: String,
    previewPath: String?,
    hasSelection: Boolean,
    accentColor: Color,
    onPickSaved: () -> Unit,
    onPickGallery: () -> Unit,
    savedTag: String,
    galleryTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (hasSelection) accentColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = accentColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                if (!previewPath.isNullOrBlank() && File(previewPath).exists()) {
                    AsyncImage(
                        model = File(previewPath),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Text(
                text = if (hasSelection) title.ifBlank { "Seçili Belge" } else "Belge seçilmedi",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (hasSelection) FontWeight.SemiBold else FontWeight.Normal,
                color = if (hasSelection) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onPickSaved,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(savedTag)
                ) {
                    Text("Kayıtlı", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                IconButton(
                    onClick = onPickGallery,
                    modifier = Modifier.testTag(galleryTag)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Galeriden seç",
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DiffItemCard(
    item: DocumentDiffItem,
    isReviewed: Boolean,
    onToggleReviewed: () -> Unit,
    checkboxTag: String
) {
    val (typeColor, typeIcon) = when (item.changeType) {
        DiffChangeType.ADDED -> MaterialTheme.colorScheme.primary to Icons.Rounded.AddCircleOutline
        DiffChangeType.REMOVED -> MaterialTheme.colorScheme.error to Icons.Rounded.RemoveCircleOutline
        DiffChangeType.MODIFIED -> MaterialTheme.colorScheme.tertiary to Icons.Rounded.Edit
    }
    val (impBg, impFg, impLabel) = when (item.importance) {
        DiffImportance.HIGH -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, "Kritik")
        DiffImportance.MEDIUM -> Triple(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, "Orta")
        DiffImportance.LOW -> Triple(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant, "Düşük")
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
            width = if (item.importance == DiffImportance.HIGH && !isReviewed) 1.5.dp else 1.dp,
            color = when {
                isReviewed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                item.importance == DiffImportance.HIGH -> typeColor.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Checkbox(
                    checked = isReviewed,
                    onCheckedChange = { onToggleReviewed() },
                    modifier = Modifier.testTag(checkboxTag)
                )
                Icon(
                    imageVector = typeIcon,
                    contentDescription = item.changeType.label,
                    tint = typeColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = item.sectionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = impBg
                ) {
                    Text(
                        text = impLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = impFg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = typeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = item.changeType.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = typeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (item.beforeText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Önceki (Belge A)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.beforeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (item.afterText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Yeni (Belge B)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.afterText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (item.impactNote.isNotBlank()) {
                Text(
                    text = "Etki: ${item.impactNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
