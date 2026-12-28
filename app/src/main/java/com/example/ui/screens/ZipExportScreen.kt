package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import androidx.compose.ui.platform.LocalContext
import com.example.core.safeLaunchActivityResult
import com.example.viewmodel.ZipExportUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZipExportScreen(
    allDocuments: List<DocumentWithPages>,
    state: ZipExportUiState,
    onBack: () -> Unit,
    onCreateArchive: (docs: List<DocumentWithPages>, name: String, includePdf: Boolean, includeTxt: Boolean, includeCsv: Boolean) -> Unit,
    onShareZip: () -> Unit,
    onSaveZipToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current

    var selectedIds by remember(allDocuments) { mutableStateOf(allDocuments.map { it.document.id }.toSet()) }
    var archiveName by remember { mutableStateOf("Belge_Arsivi") }
    var includePdf by remember { mutableStateOf(true) }
    var includeTxt by remember { mutableStateOf(true) }
    var includeCsv by remember { mutableStateOf(true) }

    val saveZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onSaveZipToUri(uri)
    }

    val allSelected = allDocuments.isNotEmpty() && selectedIds.size == allDocuments.size

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("ZIP Arşivi Oluştur", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "PDF + TXT + CSV dizin paketi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("zip_export_back_button")) {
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
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                item(key = "zip_options") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = archiveName,
                                onValueChange = { archiveName = it },
                                label = { Text("Arşiv Adı") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("zip_archive_name_input")
                            )
                            ZipOptionRow("PDF dosyalarını dahil et", "Her belge ayrı klasörde PDF olur", includePdf) { includePdf = it }
                            ZipOptionRow("Metin (.txt) dosyalarını dahil et", "OCR ve belge üst bilgileri eklenir", includeTxt) { includeTxt = it }
                            ZipOptionRow("Dizin tablosu (index.csv) ekle", "Excel uyumlu özet envanter listesi", includeCsv) { includeCsv = it }
                        }
                    }
                }

                if (state.isExporting) {
                    item(key = "zip_progress") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                                    Text(
                                        text = "Paketleniyor (${state.progressCurrent}/${state.progressTotal}): ${state.currentDocTitle}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (state.progressTotal > 0) {
                                    LinearProgressIndicator(
                                        progress = { (state.progressCurrent.toFloat() / state.progressTotal.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                if (!state.isExporting && state.errorMessage != null) {
                    item(key = "zip_error") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                if (!state.isExporting && state.zipFile != null) {
                    item(key = "zip_result") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("zip_export_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "ZIP Arşivi Hazır (${DocumentImageProcessor.formatBytes(state.zipSizeBytes)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${state.exportedDocCount} belge • ${state.entryCount} dosya paketlendi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            safeLaunchActivityResult(
                                                context = context,
                                                launcher = saveZipLauncher,
                                                input = "${archiveName.ifBlank { "Belge_Arsivi" }}.zip",
                                                source = "ZIP Arşivi Kaydet"
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("zip_save_button")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Kaydet")
                                    }
                                    Button(
                                        onClick = onShareZip,
                                        modifier = Modifier.weight(1f).testTag("zip_share_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Paylaş")
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "zip_list_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Belgeler (${selectedIds.size} / ${allDocuments.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                selectedIds = if (allSelected) emptySet() else allDocuments.map { it.document.id }.toSet()
                            },
                            modifier = Modifier.testTag("zip_select_all_button")
                        ) {
                            Text(if (allSelected) "Temizle" else "Tümü")
                        }
                    }
                }

                if (allDocuments.isEmpty()) {
                    item(key = "zip_empty") {
                        Text(
                            text = "Henüz arşivlenecek belge bulunmuyor.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(allDocuments, key = { it.document.id }) { doc ->
                        val checked = doc.document.id in selectedIds
                        Surface(
                            onClick = {
                                selectedIds = if (checked) selectedIds - doc.document.id else selectedIds + doc.document.id
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedIds = if (it) selectedIds + doc.document.id else selectedIds - doc.document.id
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.document.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${DocumentCategory.fromKey(doc.document.categoryKey).label} • ${doc.pages.size} sayfa",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "zip_create_btn") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            val chosen = allDocuments.filter { it.document.id in selectedIds }
                            onCreateArchive(chosen, archiveName, includePdf, includeTxt, includeCsv)
                        },
                        enabled = !state.isExporting && selectedIds.isNotEmpty() && (includePdf || includeTxt || includeCsv),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("zip_create_archive_button")
                    ) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ZIP Arşivi Oluştur (${selectedIds.size} belge)")
                    }
                }
            }
        }
    }
}

@Composable
private fun ZipOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
