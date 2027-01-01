package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.scanner.AutoLockTimeout
import com.example.scanner.DocumentCategory
import com.example.security.VaultSecurityManager
import com.example.ui.components.SecureScreenEffect
import com.example.ui.components.VaultSecurityCoverageStrip
import com.example.ui.components.computeVaultSecurityCoverageStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class VaultSortOrder(val label: String) {
    NEWEST("En Yeni"),
    TITLE_ASC("Ad A-Z"),
    MOST_PAGES("Sayfa Sayısı")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VaultScreen(
    lockedDocuments: List<DocumentWithPages>,
    autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    onChangeAutoLockTimeout: (AutoLockTimeout) -> Unit = {},
    onUserInteraction: () -> Unit = {},
    onCheckAutoLockExpired: () -> Boolean = { false },
    onOpenDocument: (Long) -> Unit,
    onUnlockDocument: (DocumentWithPages) -> Unit,
    onSharePdf: (DocumentWithPages) -> Unit,
    onDeleteDocument: (DocumentWithPages) -> Unit,
    onLockNow: () -> Unit,
    onOpenQuickCommand: () -> Unit = {},
    onBack: () -> Unit
) {
    SecureScreenEffect(enabled = true)
    BackHandler { onBack() }

    val context = LocalContext.current
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", trLocale) }
    var pendingDelete by remember { mutableStateOf<DocumentWithPages?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DocumentCategory.ALL) }
    var sortOrder by remember { mutableStateOf(VaultSortOrder.NEWEST) }
    var onlyMissingOcr by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onUserInteraction()
    }

    LaunchedEffect(autoLockTimeout) {
        if (autoLockTimeout.timeoutMs > 0L) {
            while (true) {
                delay(5_000L)
                if (onCheckAutoLockExpired()) {
                    onBack()
                    break
                }
            }
        }
    }

    val availableCategories = remember(lockedDocuments) {
        val cats = lockedDocuments.map { DocumentCategory.fromKey(it.document.categoryKey) }.distinct()
        listOf(DocumentCategory.ALL) + cats
    }

    val vaultCoverageStats = remember(lockedDocuments) {
        computeVaultSecurityCoverageStats(lockedDocuments)
    }

    val filteredDocuments = remember(lockedDocuments, searchQuery, selectedCategory, sortOrder, onlyMissingOcr) {
        val q = searchQuery.trim().lowercase(trLocale)
        val filtered = lockedDocuments.filter { doc ->
            val docCat = DocumentCategory.fromKey(doc.document.categoryKey)
            val catOk = selectedCategory == DocumentCategory.ALL || docCat == selectedCategory
            if (!catOk) return@filter false
            if (onlyMissingOcr && doc.document.extractedText.isNotBlank()) return@filter false
            if (q.isEmpty()) return@filter true
            doc.document.title.lowercase(trLocale).contains(q) ||
                docCat.label.lowercase(trLocale).contains(q) ||
                doc.document.tagList.any { it.lowercase(trLocale).contains(q) } ||
                doc.document.extractedText.lowercase(trLocale).contains(q)
        }
        when (sortOrder) {
            VaultSortOrder.NEWEST -> filtered.sortedByDescending { it.document.updatedAt }
            VaultSortOrder.TITLE_ASC -> filtered.sortedBy { it.document.title.lowercase(trLocale) }
            VaultSortOrder.MOST_PAGES -> filtered.sortedByDescending { it.pages.size }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("vault_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text("Gizli Kasa", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${lockedDocuments.size} şifreli belge • ${autoLockTimeout.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onUserInteraction()
                            onOpenQuickCommand()
                        },
                        modifier = Modifier.testTag("vault_quick_command_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Hızlı komut ve arama")
                    }
                    IconButton(
                        onClick = {
                            onUserInteraction()
                            showAutoLockDialog = true
                        },
                        modifier = Modifier.testTag("vault_autolock_button")
                    ) {
                        Icon(Icons.Rounded.LockClock, contentDescription = "Otomatik kilit süresi")
                    }
                    TextButton(
                        onClick = onLockNow,
                        modifier = Modifier.testTag("vault_lock_now_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kilitle")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Security info banner + auto-lock quick pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AES-256 Şifreli Depolama",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Ana listeden ve dış aramadan gizlenir; otomatik kilit: ${autoLockTimeout.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            if (lockedDocuments.isNotEmpty()) {
                VaultSecurityCoverageStrip(
                    stats = vaultCoverageStats,
                    onlyMissingOcr = onlyMissingOcr,
                    onToggleOnlyMissingOcr = {
                        onUserInteraction()
                        onlyMissingOcr = !onlyMissingOcr
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        onUserInteraction()
                        searchQuery = it
                    },
                    placeholder = { Text("Kasada başlık, etiket veya OCR metni ara…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                onUserInteraction()
                                searchQuery = ""
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("vault_search_input")
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(availableCategories) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                onUserInteraction()
                                selectedCategory = category
                            },
                            label = { Text(category.label) },
                            modifier = Modifier.testTag("vault_cat_${category.key.lowercase()}")
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                onUserInteraction()
                                val nextIdx = (sortOrder.ordinal + 1) % VaultSortOrder.entries.size
                                sortOrder = VaultSortOrder.entries[nextIdx]
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(sortOrder.label) },
                            modifier = Modifier.testTag("vault_sort_chip")
                        )
                    }
                }
            }

            if (lockedDocuments.isEmpty()) {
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
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Text(
                            text = "Gizli Kasa Boş",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Herhangi bir belgeyi açıp sağ üst menüden \"Gizli Kasaya Taşı\" seçerek şifreli saklayabilirsiniz.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (filteredDocuments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Eşleşen şifreli belge bulunamadı",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = {
                            onUserInteraction()
                            searchQuery = ""
                            selectedCategory = DocumentCategory.ALL
                        }) {
                            Text("Filtreyi Temizle")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredDocuments, key = { it.document.id }) { doc ->
                        val previewPath by produceState<String?>(initialValue = null, doc.coverPath) {
                            val raw = doc.coverPath
                            value = if (raw != null) {
                                withContext(Dispatchers.IO) {
                                    VaultSecurityManager.resolveReadablePath(context, raw)
                                }
                            } else null
                        }
                        val ocrMatchSnippet = remember(doc.document.extractedText, searchQuery) {
                            val q = searchQuery.trim()
                            if (q.length < 2) ""
                            else {
                                val text = doc.document.extractedText
                                val idx = text.indexOf(q, ignoreCase = true)
                                if (idx >= 0) {
                                    val start = (idx - 24).coerceAtLeast(0)
                                    val end = (idx + q.length + 48).coerceAtMost(text.length)
                                    text.substring(start, end).replace('\n', ' ').trim()
                                } else ""
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUserInteraction()
                                    onOpenDocument(doc.document.id)
                                }
                                .testTag("vault_doc_card_${doc.document.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 52.dp, height = 68.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (previewPath != null) {
                                        AsyncImage(
                                            model = File(previewPath!!),
                                            contentDescription = doc.document.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.document.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${DocumentCategory.fromKey(doc.document.categoryKey).label} • ${doc.pages.size} sayfa • ${dateFormatter.format(Date(doc.document.updatedAt))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ocrMatchSnippet.isNotBlank()) {
                                        Text(
                                            text = "OCR: …$ocrMatchSnippet…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (doc.document.tagList.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(top = 3.dp)
                                        ) {
                                            doc.document.tagList.take(3).forEach { tag ->
                                                Text(
                                                    text = "#$tag",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(onClick = {
                                    onUserInteraction()
                                    onSharePdf(doc)
                                }) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = "PDF Paylaş")
                                }
                                IconButton(onClick = {
                                    onUserInteraction()
                                    onUnlockDocument(doc)
                                }) {
                                    Icon(
                                        Icons.Rounded.LockOpen,
                                        contentDescription = "Kasadan çıkar",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = {
                                    onUserInteraction()
                                    pendingDelete = doc
                                }) {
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
        }
    }

    if (showAutoLockDialog) {
        AlertDialog(
            onDismissRequest = { showAutoLockDialog = false },
            title = { Text("Otomatik Kilit Süresi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Uygulama arka plana alındığında veya Kasa hareketsiz kaldığında kilitlenme süresi:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    AutoLockTimeout.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChangeAutoLockTimeout(option)
                                    onUserInteraction()
                                    showAutoLockDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = autoLockTimeout == option,
                                onClick = {
                                    onChangeAutoLockTimeout(option)
                                    onUserInteraction()
                                    showAutoLockDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(option.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoLockDialog = false }) { Text("Kapat") }
            }
        )
    }

    pendingDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Şifreli belgeyi çöp kutusuna taşı?") },
            text = { Text("\"${doc.document.title}\" belgesi çöp kutusuna taşınacak.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDocument(doc)
                        pendingDelete = null
                    }
                ) { Text("Taşı", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("İptal") }
            }
        )
    }
}
