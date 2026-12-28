package com.example.ui.screens

import com.example.ui.theme.ToolAccentSlate
import com.example.ui.theme.ToolAccentTeal

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.QrArchiveLabelData
import com.example.scanner.QrArchiveLabelHelper
import com.example.viewmodel.QrLabelUiState
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.platform.LocalContext
import com.example.core.safeLaunchActivityResult
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrArchiveLabelScreen(
    state: QrLabelUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onArchiveCodeChange: (String) -> Unit,
    onShelfLocationChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onExportPdf: () -> Unit,
    onSharePng: () -> Unit,
    onSavePdfToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSavePdfToUri(uri)
    }

    val qrPayload = remember(state.title, state.archiveCode, state.categoryLabel, state.statusLabel, state.dateText, state.shelfLocation, state.note) {
        buildString {
            appendLine("DOCSCANNER ARŞİV")
            appendLine("Kod: ${state.archiveCode.ifBlank { "-" }}")
            appendLine("Belge: ${state.title.ifBlank { "Belge" }}")
            if (state.categoryLabel.isNotBlank()) appendLine("Kategori: ${state.categoryLabel}")
            if (state.statusLabel.isNotBlank()) appendLine("Durum: ${state.statusLabel}")
            if (state.dateText.isNotBlank()) appendLine("Tarih: ${state.dateText}")
            if (state.shelfLocation.isNotBlank()) appendLine("Konum: ${state.shelfLocation}")
            if (state.note.isNotBlank()) appendLine("Not: ${state.note}")
        }.trim()
    }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(qrPayload, state.title, state.archiveCode, state.shelfLocation, state.note, state.statusLabel, state.categoryLabel) {
        val data = QrArchiveLabelData(
            title = state.title,
            archiveCode = state.archiveCode.ifBlank { "ARS-001" },
            categoryLabel = state.categoryLabel,
            statusLabel = state.statusLabel,
            statusColorArgb = state.statusColorArgb.toInt(),
            dateText = state.dateText,
            pageCount = state.pageCount,
            shelfLocation = state.shelfLocation,
            note = state.note,
            qrPayload = qrPayload
        )
        val rendered = withContext(Dispatchers.Default) {
            QrArchiveLabelHelper.renderLabelBitmap(data, widthPx = 1200, heightPx = 640)
        }
        previewBitmap = rendered
    }

    val accent = ToolAccentSlate

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "QR Arşiv Etiketi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Yazdırılabilir klasör / dosya etiketi oluştur",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("qr_label_back_button")) {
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
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live sticker preview
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "QR Arşiv Etiketi Önizleme",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1200f / 640f)
                                    .padding(6.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1200f / 640f)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(48.dp), tint = accent)
                            }
                        }
                    }
                }

                // Editable fields
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.title,
                                onValueChange = onTitleChange,
                                label = { Text("Etiket / Belge Başlığı") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qr_label_title_input")
                            )
                            OutlinedTextField(
                                value = state.archiveCode,
                                onValueChange = onArchiveCodeChange,
                                label = { Text("Arşiv Kodu") },
                                placeholder = { Text("Örn. FAT-2026-014") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qr_label_code_input")
                            )
                            OutlinedTextField(
                                value = state.shelfLocation,
                                onValueChange = onShelfLocationChange,
                                label = { Text("Klasör / Raf Konumu (isteğe bağlı)") },
                                placeholder = { Text("Örn. Mavi Klasör • Raf B2") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qr_label_location_input")
                            )
                            OutlinedTextField(
                                value = state.note,
                                onValueChange = onNoteChange,
                                label = { Text("Kısa Not (isteğe bağlı)") },
                                placeholder = { Text("Örn. Orijinal nüsha muhasebede") },
                                maxLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qr_label_note_input")
                            )
                        }
                    }
                }

                // Export actions
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onExportPdf,
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ToolAccentTeal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("qr_label_export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Yazdırılabilir PDF Etiket Paylaş", fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val code = state.archiveCode.ifBlank { "QR_Etiket" }
                                        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = savePdfLauncher,
                                        input = "Etiket_$code.pdf",
                                        source = "QR Etiket PDF Kaydet"
                                    )
                                },
                                enabled = !state.isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("qr_label_save_pdf_button")
                            ) {
                                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF Kaydet")
                            }
                            OutlinedButton(
                                onClick = onSharePng,
                                enabled = !state.isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("qr_label_share_png_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PNG Paylaş")
                            }
                        }
                    }
                }
            }
        }
    }
}
