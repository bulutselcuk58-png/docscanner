package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backup.CloudDocument
import com.example.backup.FirestoreSyncUiState
import com.example.scanner.DocumentCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface CloudTagFilter {
    data object All : CloudTagFilter
    data class Tag(val keyLower: String, val label: String) : CloudTagFilter
    data object Untagged : CloudTagFilter
}

private data class CloudTagFacet(
    val keyLower: String,
    val label: String,
    val count: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudArchiveScreen(
    firestoreSyncState: FirestoreSyncUiState,
    onAttemptSilentFirestoreSignIn: () -> Unit,
    onSignInFirestore: () -> Unit,
    onSignOutFirestore: () -> Unit,
    onSyncToFirestore: () -> Unit,
    onRestoreAllFromFirestore: () -> Unit,
    onRestoreSingleDocument: (String) -> Unit,
    onDeleteCloudDocument: (String) -> Unit,
    onUpdateCloudDocumentTags: (String, List<String>) -> Unit = { _, _ -> },
    onBatchUpdateCloudTags: (List<String>, List<String>, Boolean) -> Unit = { _, _, _ -> },
    onBatchRestoreCloudDocuments: (List<String>) -> Unit = {},
    onBatchDeleteCloudDocuments: (List<String>) -> Unit = {},
    onBack: () -> Unit
) {
    val localeTr = remember { Locale("tr", "TR") }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", localeTr) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTagFilter by remember { mutableStateOf<CloudTagFilter>(CloudTagFilter.All) }
    var previewDoc by remember { mutableStateOf<CloudDocument?>(null) }
    var pendingDeleteDoc by remember { mutableStateOf<CloudDocument?>(null) }
    var editingTagsDoc by remember { mutableStateOf<CloudDocument?>(null) }

    // Multi-select state
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedDocIds by remember { mutableStateOf(setOf<String>()) }
    var showBatchTagDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedDocIds = emptySet()
        } else {
            onBack()
        }
    }

    LaunchedEffect(Unit) {
        if (!firestoreSyncState.isAuthenticated) {
            onAttemptSilentFirestoreSignIn()
        }
    }

    val activeCloudDocs = remember(firestoreSyncState.cloudDocuments) {
        firestoreSyncState.cloudDocuments
            .filter { it.deletedAt == null }
            .sortedByDescending { doc ->
                doc.updatedAt?.toDate()?.time ?: doc.clientUpdatedAt
            }
    }

    // Drop any selected IDs that are no longer in active cloud docs
    LaunchedEffect(activeCloudDocs) {
        val validIds = activeCloudDocs.map { it.id }.toSet()
        val pruned = selectedDocIds.intersect(validIds)
        if (pruned.size != selectedDocIds.size) {
            selectedDocIds = pruned
            if (pruned.isEmpty()) isSelectionMode = false
        }
    }

    val folderNameBySyncId = remember(firestoreSyncState.cloudFolders) {
        firestoreSyncState.cloudFolders.associate { it.id to it.name }
    }

    val tagFacets = remember(activeCloudDocs, localeTr) {
        val counts = linkedMapOf<String, Pair<String, Int>>()
        activeCloudDocs.forEach { doc ->
            val seenInDoc = hashSetOf<String>()
            doc.tags.forEach { rawTag ->
                val clean = rawTag.trim()
                if (clean.isNotEmpty()) {
                    val keyLower = clean.lowercase(localeTr)
                    if (seenInDoc.add(keyLower)) {
                        val current = counts[keyLower]
                        counts[keyLower] = if (current == null) {
                            clean to 1
                        } else {
                            current.first to (current.second + 1)
                        }
                    }
                }
            }
        }
        counts.entries
            .map { (keyLower, pair) -> CloudTagFacet(keyLower, pair.first, pair.second) }
            .sortedWith(compareByDescending<CloudTagFacet> { it.count }.thenBy { it.label.lowercase(localeTr) })
    }

    val untaggedCount = remember(activeCloudDocs) {
        activeCloudDocs.count { doc -> doc.tags.none { it.isNotBlank() } }
    }

    val activeFilterKey = (selectedTagFilter as? CloudTagFilter.Tag)?.keyLower
    LaunchedEffect(tagFacets, untaggedCount, activeFilterKey) {
        if (selectedTagFilter is CloudTagFilter.Tag && tagFacets.none { it.keyLower == activeFilterKey }) {
            selectedTagFilter = CloudTagFilter.All
        } else if (selectedTagFilter is CloudTagFilter.Untagged && untaggedCount == 0) {
            selectedTagFilter = CloudTagFilter.All
        }
    }

    val filteredDocs = remember(activeCloudDocs, selectedTagFilter, searchQuery, folderNameBySyncId, localeTr) {
        val q = searchQuery.trim().lowercase(localeTr)
        activeCloudDocs.filter { doc ->
            val tagMatch = when (val filter = selectedTagFilter) {
                CloudTagFilter.All -> true
                CloudTagFilter.Untagged -> doc.tags.none { it.isNotBlank() }
                is CloudTagFilter.Tag -> doc.tags.any { it.trim().lowercase(localeTr) == filter.keyLower }
            }
            if (!tagMatch) return@filter false
            if (q.isEmpty()) return@filter true

            val folderName = doc.folderSyncId?.let { folderNameBySyncId[it] }.orEmpty()
            doc.title.lowercase(localeTr).contains(q) ||
                doc.extractedText.lowercase(localeTr).contains(q) ||
                doc.receiptMerchant.lowercase(localeTr).contains(q) ||
                folderName.lowercase(localeTr).contains(q) ||
                doc.tags.any { it.trim().lowercase(localeTr).contains(q) }
        }
    }

    fun toggleDocSelection(docId: String) {
        selectedDocIds = if (docId in selectedDocIds) {
            selectedDocIds - docId
        } else {
            selectedDocIds + docId
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    if (isSelectionMode) {
                        IconButton(
                            onClick = {
                                isSelectionMode = false
                                selectedDocIds = emptySet()
                            },
                            modifier = Modifier.testTag("cloud_archive_exit_select_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Seçimi iptal et")
                        }
                    } else {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("cloud_archive_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (isSelectionMode) {
                                "${selectedDocIds.size} belge seçili"
                            } else {
                                "Bulut Arşivi"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (firestoreSyncState.isAuthenticated && !isSelectionMode) {
                            Text(
                                text = "${activeCloudDocs.size} senkronize belge",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (firestoreSyncState.isAuthenticated) {
                        if (isSelectionMode) {
                            val visibleIds = filteredDocs.map { it.id }.toSet()
                            val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedDocIds }
                            IconButton(
                                onClick = {
                                    selectedDocIds = if (allVisibleSelected) {
                                        selectedDocIds - visibleIds
                                    } else {
                                        selectedDocIds + visibleIds
                                    }
                                },
                                enabled = filteredDocs.isNotEmpty(),
                                modifier = Modifier.testTag("cloud_archive_select_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelectAll,
                                    contentDescription = if (allVisibleSelected) "Seçimi temizle" else "Tümünü seç",
                                    tint = if (allVisibleSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            if (activeCloudDocs.isNotEmpty()) {
                                IconButton(
                                    onClick = { isSelectionMode = true },
                                    modifier = Modifier.testTag("cloud_archive_select_mode_button")
                                ) {
                                    Icon(Icons.Rounded.Checklist, contentDescription = "Çoklu seçim")
                                }
                            }
                            IconButton(
                                onClick = onSyncToFirestore,
                                enabled = !firestoreSyncState.isSyncing,
                                modifier = Modifier.testTag("cloud_archive_sync_button")
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = "Buluta eşitle")
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (firestoreSyncState.isAuthenticated && isSelectionMode) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .testTag("cloud_archive_batch_bar")
                ) {
                    val hasSelection = selectedDocIds.isNotEmpty()
                    val selectedUnlockedDocs = activeCloudDocs.filter { it.id in selectedDocIds && !it.locked }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showBatchTagDialog = true },
                            enabled = hasSelection && !firestoreSyncState.isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cloud_archive_batch_tag_button")
                        ) {
                            Icon(Icons.Rounded.Label, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Etiketle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = {
                                val ids = selectedUnlockedDocs.map { it.id }
                                if (ids.isNotEmpty()) {
                                    onBatchRestoreCloudDocuments(ids)
                                    isSelectionMode = false
                                    selectedDocIds = emptySet()
                                }
                            },
                            enabled = selectedUnlockedDocs.isNotEmpty() && !firestoreSyncState.isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cloud_archive_batch_restore_button")
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("İndir", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = { showBatchDeleteConfirm = true },
                            enabled = hasSelection && !firestoreSyncState.isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cloud_archive_batch_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = if (hasSelection) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Sil",
                                color = if (hasSelection) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (!firestoreSyncState.isAuthenticated) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = "Firebase Firestore Bulut Arşivi",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Bulutta senkronize edilen belgelerinizi görüntülemek, etiketlerini düzenlemek ve cihazınıza indirmek için Google hesabınızla giriş yapın.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                        Button(
                            onClick = onSignInFirestore,
                            enabled = !firestoreSyncState.isSigningIn && !firestoreSyncState.isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("cloud_archive_google_signin_button")
                        ) {
                            if (firestoreSyncState.isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Google ile Giriş Yapılıyor…")
                            } else {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Google ile Giriş Yap")
                            }
                        }
                    }
                }

                if (!firestoreSyncState.errorMessage.isNullOrBlank()) {
                    CloudArchiveBanner(
                        text = firestoreSyncState.errorMessage,
                        isError = true
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isSelectionMode) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.CloudDone,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = firestoreSyncState.userEmail.ifBlank { "Google Hesabı Bağlı" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${activeCloudDocs.size} belge • ${tagFacets.size} etiket • ${firestoreSyncState.cloudFolders.size} klasör",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = onSignOutFirestore,
                                        enabled = !firestoreSyncState.isSyncing,
                                        modifier = Modifier.testTag("cloud_archive_signout_button")
                                    ) {
                                        Text("Çıkış")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onSyncToFirestore,
                                        enabled = !firestoreSyncState.isSyncing,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("cloud_archive_sync_now_button")
                                    ) {
                                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Buluta Eşitle")
                                    }
                                    OutlinedButton(
                                        onClick = onRestoreAllFromFirestore,
                                        enabled = !firestoreSyncState.isSyncing && activeCloudDocs.isNotEmpty(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("cloud_archive_restore_all_button")
                                    ) {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tümünü Al")
                                    }
                                }

                                if (firestoreSyncState.isSyncing) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = firestoreSyncState.syncStatusText.ifBlank { "Bulut işlemi sürüyor…" },
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                } else if (!firestoreSyncState.errorMessage.isNullOrBlank()) {
                                    CloudArchiveBanner(text = firestoreSyncState.errorMessage, isError = true)
                                } else if (firestoreSyncState.lastResultText.isNotBlank()) {
                                    CloudArchiveBanner(text = firestoreSyncState.lastResultText, isError = false)
                                }
                            }
                        }
                    }
                } else if (firestoreSyncState.isSyncing) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = firestoreSyncState.syncStatusText.ifBlank { "Bulut işlemi sürüyor…" },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Bulut belgelerinde başlık, OCR veya etiket ara…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_archive_search_input")
                    )
                }

                if (activeCloudDocs.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Etikete Göre Filtrele",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (selectedTagFilter != CloudTagFilter.All || searchQuery.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            selectedTagFilter = CloudTagFilter.All
                                            searchQuery = ""
                                        },
                                        modifier = Modifier.testTag("cloud_archive_reset_filters_button")
                                    ) {
                                        Text("Filtreyi Sıfırla")
                                    }
                                }
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cloud_archive_tag_filter_row")
                            ) {
                                item(key = "tag_all") {
                                    FilterChip(
                                        selected = selectedTagFilter == CloudTagFilter.All,
                                        onClick = { selectedTagFilter = CloudTagFilter.All },
                                        label = { Text("Tümü (${activeCloudDocs.size})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("cloud_archive_tag_all")
                                    )
                                }
                                items(tagFacets, key = { it.keyLower }) { facet ->
                                    val isSelected = (selectedTagFilter as? CloudTagFilter.Tag)?.keyLower == facet.keyLower
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedTagFilter = if (isSelected) {
                                                CloudTagFilter.All
                                            } else {
                                                CloudTagFilter.Tag(facet.keyLower, facet.label)
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Label,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("#${facet.label} (${facet.count})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag("cloud_archive_tag_${facet.keyLower}")
                                    )
                                }
                                if (untaggedCount > 0) {
                                    item(key = "tag_untagged") {
                                        val isSelected = selectedTagFilter == CloudTagFilter.Untagged
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedTagFilter = if (isSelected) {
                                                    CloudTagFilter.All
                                                } else {
                                                    CloudTagFilter.Untagged
                                                }
                                            },
                                            label = { Text("Etiketsiz ($untaggedCount)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("cloud_archive_tag_untagged")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (firestoreSyncState.isCloudLoading && activeCloudDocs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Bulut arşivi yükleniyor…", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                } else if (activeCloudDocs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_archive_empty_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Bulutta Henüz Belge Yok",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Cihazınızdaki taranmış belgeleri ve etiketleri Firestore bulutuna yüklemek için \"Buluta Eşitle\" butonuna dokunun.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (filteredDocs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_archive_no_matches_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Seçilen filtreye uygun belge bulunamadı",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = {
                                        selectedTagFilter = CloudTagFilter.All
                                        searchQuery = ""
                                    },
                                    modifier = Modifier.testTag("cloud_archive_clear_filters_button")
                                ) {
                                    Text("Tüm Belgeleri Göster")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "${filteredDocs.size} belge listeleniyor" +
                                if (!isSelectionMode) " • Çoklu seçim için basılı tutun" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(filteredDocs, key = { it.id }) { cloudDoc ->
                        val isSelected = cloudDoc.id in selectedDocIds
                        CloudArchiveDocCard(
                            doc = cloudDoc,
                            folderName = cloudDoc.folderSyncId?.let { folderNameBySyncId[it] },
                            dateFormatter = dateFormatter,
                            activeTagKeyLower = (selectedTagFilter as? CloudTagFilter.Tag)?.keyLower,
                            isBusy = firestoreSyncState.isSyncing,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onCardClick = {
                                if (isSelectionMode) {
                                    toggleDocSelection(cloudDoc.id)
                                } else {
                                    previewDoc = cloudDoc
                                }
                            },
                            onCardLongClick = {
                                if (!isSelectionMode) {
                                    isSelectionMode = true
                                    selectedDocIds = selectedDocIds + cloudDoc.id
                                } else {
                                    toggleDocSelection(cloudDoc.id)
                                }
                            },
                            onToggleSelected = { toggleDocSelection(cloudDoc.id) },
                            onTagClick = { tagLabel ->
                                val keyLower = tagLabel.trim().lowercase(localeTr)
                                val current = (selectedTagFilter as? CloudTagFilter.Tag)?.keyLower
                                selectedTagFilter = if (current == keyLower) {
                                    CloudTagFilter.All
                                } else {
                                    CloudTagFilter.Tag(keyLower, tagLabel.trim())
                                }
                            },
                            onEditTags = { editingTagsDoc = cloudDoc },
                            onPreviewOcr = { previewDoc = cloudDoc },
                            onDownloadToDevice = { onRestoreSingleDocument(cloudDoc.id) },
                            onRequestDelete = { pendingDeleteDoc = cloudDoc }
                        )
                    }
                }
            }
        }
    }

    previewDoc?.let { doc ->
        val folderName = doc.folderSyncId?.let { folderNameBySyncId[it] }
        val categoryLabel = DocumentCategory.entries.firstOrNull {
            it.key.equals(doc.categoryKey, ignoreCase = true)
        }?.label ?: "Diğer"
        AlertDialog(
            onDismissRequest = { previewDoc = null },
            title = {
                Text(
                    text = doc.title.ifBlank { "Belge" },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = buildString {
                            append("$categoryLabel • ${doc.pageCount} sayfa")
                            if (!folderName.isNullOrBlank()) append(" • $folderName")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (doc.tags.isNotEmpty()) {
                        Text(
                            text = doc.tags.filter { it.isNotBlank() }.joinToString("  ") { "#${it.trim()}" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = doc.extractedText.trim().ifBlank { "Bu belge için henüz OCR metni senkronize edilmemiş." },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = doc.id
                        previewDoc = null
                        onRestoreSingleDocument(targetId)
                    },
                    enabled = !firestoreSyncState.isSyncing && !doc.locked
                ) {
                    Text("Cihaza İndir")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            previewDoc = null
                            editingTagsDoc = doc
                        }
                    ) {
                        Text("Etiketle")
                    }
                    TextButton(onClick = { previewDoc = null }) {
                        Text("Kapat")
                    }
                }
            }
        )
    }

    editingTagsDoc?.let { targetDoc ->
        CloudTagEditorDialog(
            title = "\"${targetDoc.title.ifBlank { "Belge" }}\" Etiketleri",
            initialTags = targetDoc.tags,
            suggestedTags = tagFacets.map { it.label },
            showReplaceToggle = false,
            onConfirm = { newTags, _ ->
                editingTagsDoc = null
                onUpdateCloudDocumentTags(targetDoc.id, newTags)
            },
            onDismiss = { editingTagsDoc = null }
        )
    }

    if (showBatchTagDialog && selectedDocIds.isNotEmpty()) {
        CloudTagEditorDialog(
            title = "Seçili ${selectedDocIds.size} Belgeyi Etiketle",
            initialTags = emptyList(),
            suggestedTags = tagFacets.map { it.label },
            showReplaceToggle = true,
            onConfirm = { newTags, replaceExisting ->
                val ids = selectedDocIds.toList()
                showBatchTagDialog = false
                isSelectionMode = false
                selectedDocIds = emptySet()
                onBatchUpdateCloudTags(ids, newTags, replaceExisting)
            },
            onDismiss = { showBatchTagDialog = false }
        )
    }

    pendingDeleteDoc?.let { targetDoc ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDoc = null },
            title = { Text("Buluttan Kaldır?") },
            text = {
                Text("\"${targetDoc.title.ifBlank { "Belge" }}\" kaydı ve bulut sayfaları Firebase Firestore hesabınızdan silinecek. Cihazınızdaki kopya korunur.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val docId = targetDoc.id
                        pendingDeleteDoc = null
                        onDeleteCloudDocument(docId)
                    },
                    modifier = Modifier.testTag("cloud_archive_confirm_delete_button")
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDoc = null }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showBatchDeleteConfirm && selectedDocIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("${selectedDocIds.size} Belgeyi Buluttan Sil?") },
            text = {
                Text("Seçili ${selectedDocIds.size} bulut belgesi ve sayfaları Firestore hesabınızdan kalıcı olarak kaldırılacak. Cihazdaki yerel kopyalar silinmez.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ids = selectedDocIds.toList()
                        showBatchDeleteConfirm = false
                        isSelectionMode = false
                        selectedDocIds = emptySet()
                        onBatchDeleteCloudDocuments(ids)
                    },
                    modifier = Modifier.testTag("cloud_archive_confirm_batch_delete_button")
                ) {
                    Text("Tümünü Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text("İptal")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloudTagEditorDialog(
    title: String,
    initialTags: List<String>,
    suggestedTags: List<String>,
    showReplaceToggle: Boolean,
    onConfirm: (List<String>, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var tags by remember(initialTags) {
        mutableStateOf(initialTags.map { it.trim() }.filter { it.isNotEmpty() }.distinct())
    }
    var newTagInput by remember { mutableStateOf("") }
    var replaceExisting by remember { mutableStateOf(false) }
    val localeTr = remember { Locale("tr", "TR") }

    val availableSuggestions = remember(suggestedTags, tags, localeTr) {
        val currentLower = tags.map { it.lowercase(localeTr) }.toSet()
        suggestedTags.filter { it.lowercase(localeTr) !in currentLower }.take(10)
    }

    fun addCurrentInput() {
        val parts = newTagInput.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) {
            val currentLower = tags.map { it.lowercase(localeTr) }.toMutableSet()
            val added = parts.filter { currentLower.add(it.lowercase(localeTr)) }
            tags = (tags + added).take(20)
            newTagInput = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagInput,
                        onValueChange = { newTagInput = it },
                        label = { Text("Yeni etiket (ör. vergi, garanti)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cloud_tag_dialog_input")
                    )
                    IconButton(
                        onClick = { addCurrentInput() },
                        enabled = newTagInput.trim().isNotEmpty(),
                        modifier = Modifier.testTag("cloud_tag_dialog_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Etiket ekle")
                    }
                }

                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { tags = tags.filterNot { it == tag } },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "$tag etiketini kaldır",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (showReplaceToggle && !replaceExisting) {
                            "Eklemek istediğiniz etiketleri yazın veya aşağıdan seçin."
                        } else {
                            "Henüz etiket eklenmedi."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (availableSuggestions.isNotEmpty()) {
                    Text(
                        text = "Hızlı Etiket Önerileri",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableSuggestions.forEach { suggestion ->
                            SuggestionChip(
                                onClick = {
                                    if (tags.size < 20) {
                                        tags = tags + suggestion
                                    }
                                },
                                label = { Text("+ #$suggestion") }
                            )
                        }
                    }
                }

                if (showReplaceToggle) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mevcut etiketlerin üzerine yaz",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = if (replaceExisting) {
                                    "Eski etiketler kaldırılıp yalnızca yukarıdakiler atanır."
                                } else {
                                    "Seçilen belgelerin mevcut etiketlerine eklenir."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = replaceExisting,
                            onCheckedChange = { replaceExisting = it },
                            modifier = Modifier.testTag("cloud_batch_tag_replace_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            val pendingClean = newTagInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val effectiveTags = (tags + pendingClean).distinct().take(20)
            Button(
                onClick = { onConfirm(effectiveTags, replaceExisting) },
                enabled = if (showReplaceToggle && !replaceExisting) effectiveTags.isNotEmpty() else true,
                modifier = Modifier.testTag("cloud_tag_dialog_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun CloudArchiveDocCard(
    doc: CloudDocument,
    folderName: String?,
    dateFormatter: SimpleDateFormat,
    activeTagKeyLower: String?,
    isBusy: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onCardClick: () -> Unit,
    onCardLongClick: () -> Unit,
    onToggleSelected: () -> Unit,
    onTagClick: (String) -> Unit,
    onEditTags: () -> Unit,
    onPreviewOcr: () -> Unit,
    onDownloadToDevice: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val categoryLabel = remember(doc.categoryKey) {
        DocumentCategory.entries.firstOrNull {
            it.key.equals(doc.categoryKey, ignoreCase = true)
        }?.label ?: "Diğer"
    }
    val updatedMs = doc.updatedAt?.toDate()?.time ?: doc.clientUpdatedAt.takeIf { it > 0L }
    val dateText = remember(updatedMs) { updatedMs?.let { dateFormatter.format(Date(it)) } ?: "" }
    val cleanTags = remember(doc.tags) { doc.tags.map { it.trim() }.filter { it.isNotEmpty() } }
    val localeTr = remember { Locale("tr", "TR") }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onCardClick,
                onLongClick = onCardLongClick
            )
            .testTag("cloud_archive_doc_card_${doc.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSelectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelected() },
                        modifier = Modifier.testTag("cloud_archive_checkbox_${doc.id}")
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.title.ifBlank { "Belge" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append("$categoryLabel • ${doc.pageCount} sayfa")
                            if (dateText.isNotBlank()) append(" • $dateText")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (doc.pinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Sabitlenmiş",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (doc.favorite) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Favori",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (doc.locked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Kilitli kasa belgesi",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (!folderName.isNullOrBlank() || doc.receiptMerchant.isNotBlank() || doc.receiptTotal.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!folderName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = folderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    if (doc.receiptMerchant.isNotBlank() || doc.receiptTotal.isNotBlank()) {
                        val receiptSummary = listOf(doc.receiptMerchant, doc.receiptTotal)
                            .filter { it.isNotBlank() }
                            .joinToString(" • ")
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = receiptSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            if (doc.extractedText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPreviewOcr)
                        .testTag("cloud_archive_ocr_preview_${doc.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextSnippet,
                            contentDescription = "OCR metnini önizle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = doc.extractedText.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                cleanTags.forEach { tag ->
                    val isTagActive = activeTagKeyLower == tag.lowercase(localeTr)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isTagActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onTagClick(tag) }
                            .testTag("cloud_archive_card_tag_${doc.id}_$tag")
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isTagActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isTagActive) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                if (!isSelectionMode) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(enabled = !isBusy, onClick = onEditTags)
                            .testTag("cloud_archive_edit_tags_chip_${doc.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Bulut etiketlerini düzenle",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (cleanTags.isEmpty()) "Etiket Ekle" else "Düzenle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (!isSelectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = onDownloadToDevice,
                        enabled = !isBusy && !doc.locked,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("cloud_archive_download_doc_${doc.id}")
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (doc.locked) "Kasa Gizli" else "Cihaza İndir")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEditTags,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("cloud_archive_edit_tags_${doc.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Label,
                                contentDescription = "Etiketleri düzenle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onRequestDelete,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("cloud_archive_delete_doc_${doc.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Buluttan sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudArchiveBanner(text: String, isError: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
