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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.safeLaunchActivityResult
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.ExternalPdfSplitterHelper
import com.example.scanner.PdfSplitMode
import com.example.viewmodel.ExternalPdfSplitUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExternalPdfSplitterScreen(
    state: ExternalPdfSplitUiState,
    onBack: () -> Unit,
    onPickPdfUri: (Uri) -> Unit,
    onModeChange: (PdfSplitMode) -> Unit,
    onRangeChange: (String) -> Unit,
    onPagesPerPartChange: (Int) -> Unit,
    onOutputNameChange: (String) -> Unit,
    onRunSplit: () -> Unit,
    onShareOutput: () -> Unit,
    onSaveOutputToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickPdfUri(uri)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSaveOutputToUri(uri)
    }

    val saveZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onSaveOutputToUri(uri)
    }

    val parsedPages = remember(state.rangeSpec, state.pageCount) {
        ExternalPdfSplitterHelper.parsePageRange(state.rangeSpec, state.pageCount)
    }
    val estimatedParts = if (state.pageCount > 0) {
        (state.pageCount + state.pagesPerPart - 1) / state.pagesPerPart
    } else 0
    val accent = MaterialTheme.colorScheme.primary

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "PDF Böl & Sayfa Çıkar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Harici PDF'ten aralık seç veya parçalara böl",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pdf_splitter_back_button")) {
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
                // Pick PDF card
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
                            if (state.sourcePdfPath != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.errorContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureAsPdf,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${state.pageCount} sayfa • ${DocumentImageProcessor.formatBytes(state.sourceSizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.CallSplit, contentDescription = null, tint = accent)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Bölünecek PDF dosyasını seçin",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Belirli sayfaları çıkarın veya eşit parçalara ayırın.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    safeLaunchActivityResult(
                                        context = context,
                                        launcher = pdfPicker,
                                        input = arrayOf("application/pdf"),
                                        source = "PDF Bölücü Dosya Seçimi",
                                        fallbackMessage = "PDF seçici açılamadı."
                                    )
                                },
                                enabled = !state.isLoadingSource && !state.isSplitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pdf_splitter_pick_button")
                            ) {
                                if (state.isLoadingSource) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("PDF yükleniyor…")
                                } else {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (state.sourcePdfPath == null) "PDF Seç" else "Farklı PDF Seç")
                                }
                            }
                        }
                    }
                }

                if (state.sourcePdfPath != null) {
                    // Mode chips
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Bölme Yöntemi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PdfSplitMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = state.mode == mode,
                                        onClick = { onModeChange(mode) },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("pdf_splitter_mode_${mode.key.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    // Mode-specific controls
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (state.mode == PdfSplitMode.PAGE_RANGE) {
                                    OutlinedTextField(
                                        value = state.rangeSpec,
                                        onValueChange = onRangeChange,
                                        label = { Text("Sayfa aralığı (örn. 1-3, 5)") },
                                        placeholder = { Text("1-${minOf(3, state.pageCount)}") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pdf_splitter_range_input")
                                    )
                                    val previewText = if (parsedPages.isEmpty()) {
                                        "Geçerli bir sayfa numarası veya aralığı girin (1–${state.pageCount})."
                                    } else {
                                        "Çıkarılacak (${parsedPages.size} sayfa): ${parsedPages.take(16).joinToString(", ")}${if (parsedPages.size > 16) "…" else ""}"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (parsedPages.isEmpty()) {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        } else {
                                            accent.copy(alpha = 0.12f)
                                        }
                                    ) {
                                        Text(
                                            text = previewText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (parsedPages.isEmpty()) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                accent
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Her parçadaki sayfa sayısı",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        IconButton(
                                            onClick = { onPagesPerPartChange((state.pagesPerPart - 1).coerceAtLeast(1)) },
                                            enabled = state.pagesPerPart > 1,
                                            modifier = Modifier.testTag("pdf_splitter_dec_button")
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Azalt")
                                        }
                                        Text(
                                            text = "${state.pagesPerPart} sayfa",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = { onPagesPerPartChange((state.pagesPerPart + 1).coerceAtMost(maxOf(1, state.pageCount))) },
                                            enabled = state.pagesPerPart < state.pageCount,
                                            modifier = Modifier.testTag("pdf_splitter_inc_button")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Artır")
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = accent.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "$estimatedParts parça",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (estimatedParts > 1) {
                                            "Birden fazla parça tek bir ZIP arşivinde paketlenir."
                                        } else {
                                            "Tek parça oluşacağı için PDF olarak dışa aktarılır."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                OutlinedTextField(
                                    value = state.outputName,
                                    onValueChange = onOutputNameChange,
                                    label = { Text("Çıktı adı") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_splitter_output_name_input")
                                )
                            }
                        }
                    }

                    // Action button
                    item {
                        val canRun = !state.isSplitting && (
                            state.mode == PdfSplitMode.EVERY_N_PAGES || parsedPages.isNotEmpty()
                        )
                        Button(
                            onClick = onRunSplit,
                            enabled = canRun,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("pdf_splitter_run_button")
                        ) {
                            if (state.isSplitting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("İşleniyor…", fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.CallSplit, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.mode == PdfSplitMode.PAGE_RANGE) {
                                        "Seçilen Sayfaları Çıkar"
                                    } else {
                                        "$estimatedParts Parçaya Böl"
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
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
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }

                state.outputFile?.let { outFile ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (state.outputIsZip) "Parçalar ZIP Olarak Hazır" else "Yeni PDF Hazır",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            text = if (state.outputIsZip) {
                                                "${state.outputPartCount} PDF dosyası • ${DocumentImageProcessor.formatBytes(state.outputSizeBytes)}"
                                            } else {
                                                "${state.outputPageCount} sayfa • ${DocumentImageProcessor.formatBytes(state.outputSizeBytes)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val ext = if (state.outputIsZip) ".zip" else ".pdf"
                                            val name = state.outputName.ifBlank { "Bolunmus_PDF" }
                                                .removeSuffix(".pdf")
                                                .removeSuffix(".zip") + ext
                                            if (state.outputIsZip) {
                                                safeLaunchActivityResult(
                                                    context = context,
                                                    launcher = saveZipLauncher,
                                                    input = name,
                                                    source = "PDF Bölücü ZIP Kaydetme",
                                                    fallbackMessage = "ZIP kaydetme penceresi açılamadı."
                                                )
                                            } else {
                                                safeLaunchActivityResult(
                                                    context = context,
                                                    launcher = savePdfLauncher,
                                                    input = name,
                                                    source = "PDF Bölücü Kaydetme",
                                                    fallbackMessage = "PDF kaydetme penceresi açılamadı."
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pdf_splitter_save_button")
                                    ) {
                                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Kaydet")
                                    }
                                    Button(
                                        onClick = onShareOutput,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.tertiary,
                                            contentColor = MaterialTheme.colorScheme.onTertiary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pdf_splitter_share_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Paylaş")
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
