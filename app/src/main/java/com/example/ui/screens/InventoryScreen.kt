package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.safeCopyPlainText
import com.example.core.safeSharePlainText
import com.example.data.DocumentWithPages
import com.example.scanner.InventoryItem
import com.example.ui.components.InventorySortOption
import com.example.ui.components.InventoryWarrantyFilter
import com.example.ui.components.filterAndSortInventory
import com.example.ui.components.formatInventorySummaryReport
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    items: List<InventoryItem>,
    allDocuments: List<DocumentWithPages>,
    isAiExtracting: Boolean,
    onAddOrUpdate: (InventoryItem) -> Unit,
    onDelete: (String) -> Unit,
    onExtractFromDocument: (DocumentWithPages) -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenLinkedDocument: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedLocation by remember { mutableStateOf("Tümü") }
    var selectedWarranty by remember { mutableStateOf(InventoryWarrantyFilter.ALL) }
    var selectedSort by remember { mutableStateOf(InventorySortOption.NEWEST) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDocPicker by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val locations = listOf("Tümü", "Ev", "Ofis", "Diğer")

    val filtered = remember(items, searchQuery, selectedLocation, selectedWarranty, selectedSort) {
        filterAndSortInventory(
            items = items,
            query = searchQuery,
            location = selectedLocation,
            warrantyFilter = selectedWarranty,
            sortOption = selectedSort
        )
    }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedLocation != "Tümü" ||
        selectedWarranty != InventoryWarrantyFilter.ALL ||
        selectedSort != InventorySortOption.NEWEST

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Ev & Ofis Envanteri", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("inventory_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onExportPdf,
                        enabled = items.isNotEmpty(),
                        modifier = Modifier.testTag("inventory_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "PDF olarak dışa aktar")
                    }
                    IconButton(
                        onClick = onExportCsv,
                        enabled = items.isNotEmpty(),
                        modifier = Modifier.testTag("inventory_export_csv_button")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = "CSV olarak dışa aktar")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showEditDialog = true
                },
                modifier = Modifier.testTag("inventory_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Yeni envanter kaydı")
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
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
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "${items.size} Kayıtlı Eşya • Garanti Takip Defteri",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Fatura veya garanti belgelerinizden marka, model, seri no ve garanti bitiş tarihlerini yapay zeka ile otomatik çıkarın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showDocPicker = true },
                            enabled = !isAiExtracting && allDocuments.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inventory_ai_extract_button")
                        ) {
                            if (isAiExtracting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Belgeden Ayıklanıyor...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("YZ ile Belgeden Ayıkla")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val report = formatInventorySummaryReport(filtered)
                                    scope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Envanter Özeti",
                                            text = report,
                                            source = "Envanter Özeti Kopyalama",
                                            onSuccess = {
                                                Toast.makeText(context, "Envanter özeti kopyalandı", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                enabled = filtered.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("inventory_copy_summary_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Özeti Kopyala", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    val report = formatInventorySummaryReport(filtered)
                                    safeSharePlainText(
                                        context = context,
                                        subject = "docscanner Envanter Özeti",
                                        text = report,
                                        chooserTitle = "Envanter Özetini Paylaş",
                                        source = "Envanter Özeti Paylaşımı"
                                    )
                                },
                                enabled = filtered.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("inventory_share_summary_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Paylaş", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Ürün, marka veya seri no ara...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("inventory_search_clear")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_search_input")
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(locations) { loc ->
                            FilterChip(
                                selected = selectedLocation == loc,
                                onClick = { selectedLocation = loc },
                                label = { Text(loc) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("inventory_filter_${loc.lowercase()}")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(InventoryWarrantyFilter.entries, key = { it.name }) { wf ->
                            FilterChip(
                                selected = selectedWarranty == wf,
                                onClick = { selectedWarranty = wf },
                                label = { Text(wf.label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("inventory_warranty_${wf.name.lowercase()}")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(InventorySortOption.entries, key = { it.name }) { sortOpt ->
                            FilterChip(
                                selected = selectedSort == sortOpt,
                                onClick = { selectedSort = sortOpt },
                                label = { Text("Sırala: ${sortOpt.label}") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("inventory_sort_${sortOpt.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${filtered.size} / ${items.size} kayıt gösteriliyor",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (hasActiveFilters) {
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedLocation = "Tümü"
                                    selectedWarranty = InventoryWarrantyFilter.ALL
                                    selectedSort = InventorySortOption.NEWEST
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("inventory_reset_filters_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sıfırla")
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (items.isEmpty()) "Envanter defteriniz henüz boş." else "Filtreye uygun kayıt bulunamadı.",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (items.isEmpty()) {
                                    "Sağ alttaki + düğmesiyle veya YZ ile belgeden ayıklayarak kayıt ekleyebilirsiniz."
                                } else {
                                    "Arama veya garanti filtresini temizleyip tekrar deneyebilirsiniz."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (items.isNotEmpty() && hasActiveFilters) {
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedLocation = "Tümü"
                                        selectedWarranty = InventoryWarrantyFilter.ALL
                                        selectedSort = InventorySortOption.NEWEST
                                    },
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .heightIn(min = 48.dp)
                                        .testTag("inventory_empty_reset_filters_button")
                                ) {
                                    Text("Filtreleri Sıfırla")
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inventory_item_card_${item.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.brandModel.isNotBlank()) {
                                        Text(
                                            text = item.brandModel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = item.location,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val metaParts = listOfNotNull(
                                item.serialNumber.takeIf { it.isNotBlank() }?.let { "Seri: $it" },
                                item.purchaseDate.takeIf { it.isNotBlank() }?.let { "Alış: $it" },
                                item.warrantyEndDate.takeIf { it.isNotBlank() }?.let { "Garanti: $it" },
                                item.priceText.takeIf { it.isNotBlank() }?.let { "Tutar: $it" }
                            )
                            if (metaParts.isNotEmpty()) {
                                Text(
                                    text = metaParts.joinToString("  •  "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.notes.isNotBlank()) {
                                Text(
                                    text = item.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (item.linkedDocId != null) {
                                    TextButton(
                                        onClick = { onOpenLinkedDocument(item.linkedDocId) },
                                        modifier = Modifier.testTag("inventory_open_doc_${item.id}")
                                    ) {
                                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Belge")
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingItem = item
                                        showEditDialog = true
                                    },
                                    modifier = Modifier.testTag("inventory_edit_${item.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Düzenle")
                                }
                                IconButton(
                                    onClick = { pendingDeleteId = item.id },
                                    modifier = Modifier.testTag("inventory_delete_${item.id}")
                                ) {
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

    if (showEditDialog) {
        InventoryEditDialog(
            initial = editingItem,
            onDismiss = { showEditDialog = false },
            onSave = { saved ->
                onAddOrUpdate(saved)
                showEditDialog = false
            }
        )
    }

    if (showDocPicker) {
        ModalBottomSheet(onDismissRequest = { showDocPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Fiş veya Garanti Belgesi Seçin",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(340.dp)
                ) {
                    items(allDocuments, key = { it.document.id }) { doc ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showDocPicker = false
                                    onExtractFromDocument(doc)
                                }
                                .testTag("inventory_pick_doc_${doc.document.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.document.title.ifBlank { "Belge" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${doc.pages.size} sayfa",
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
    }

    pendingDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Kaydı Sil") },
            text = { Text("Bu envanter kaydını silmek istediğinize emin misiniz?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(idToDelete)
                        pendingDeleteId = null
                    },
                    modifier = Modifier.testTag("inventory_confirm_delete_button")
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun InventoryEditDialog(
    initial: InventoryItem?,
    onDismiss: () -> Unit,
    onSave: (InventoryItem) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var brandModel by remember { mutableStateOf(initial?.brandModel.orEmpty()) }
    var serialNumber by remember { mutableStateOf(initial?.serialNumber.orEmpty()) }
    var purchaseDate by remember { mutableStateOf(initial?.purchaseDate.orEmpty()) }
    var warrantyEndDate by remember { mutableStateOf(initial?.warrantyEndDate.orEmpty()) }
    var priceText by remember { mutableStateOf(initial?.priceText.orEmpty()) }
    var location by remember { mutableStateOf(initial?.location ?: "Ev") }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Yeni Envanter Kaydı" else "Kaydı Düzenle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ürün Adı *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_dialog_name_input")
                )
                OutlinedTextField(
                    value = brandModel,
                    onValueChange = { brandModel = it },
                    label = { Text("Marka / Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = serialNumber,
                    onValueChange = { serialNumber = it },
                    label = { Text("Seri No / IMEI") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Ev", "Ofis", "Diğer").forEach { loc ->
                        FilterChip(
                            selected = location == loc,
                            onClick = { location = loc },
                            label = { Text(loc) }
                        )
                    }
                }
                OutlinedTextField(
                    value = purchaseDate,
                    onValueChange = { purchaseDate = it },
                    label = { Text("Alış Tarihi (ör. 12.04.2025)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = warrantyEndDate,
                    onValueChange = { warrantyEndDate = it },
                    label = { Text("Garanti Bitiş Tarihi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Tutar (ör. 18.500 TL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Not") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(
                            InventoryItem(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                name = trimmed,
                                brandModel = brandModel.trim(),
                                serialNumber = serialNumber.trim(),
                                purchaseDate = purchaseDate.trim(),
                                warrantyEndDate = warrantyEndDate.trim(),
                                priceText = priceText.trim(),
                                location = location,
                                notes = notes.trim(),
                                linkedDocId = initial?.linkedDocId,
                                createdAt = initial?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("inventory_dialog_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
