package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.core.safeLaunchActivityResult
import com.example.core.safeOpenPdfFile
import com.example.core.safeSharePlainText
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.PdfCompressLevel
import com.example.scanner.PdfTargetSizePreset
import com.example.scanner.sanitizeCompressedPdfBaseName
import com.example.ui.components.ZoomableDocumentContainer
import com.example.ui.components.buildPdfCompressionUseCasePresets
import com.example.ui.components.computePdfCompressionStats
import com.example.ui.components.estimateCompressedPdfSize
import com.example.ui.components.formatPdfBytes
import com.example.ui.components.formatPdfCompressionSummary
import com.example.ui.components.recommendPdfCompressionTip
import com.example.viewmodel.PdfCompressorUiState
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfCompressorScreen(
    state: PdfCompressorUiState,
    onBack: () -> Unit,
    onPickPdfUri: (Uri) -> Unit,
    onSelectLevel: (PdfCompressLevel) -> Unit,
    onSelectTargetPreset: (PdfTargetSizePreset) -> Unit = {},
    onCustomTargetMbChange: (Float) -> Unit = {},
    onToggleGrayscale: (Boolean) -> Unit,
    onQualityChange: (Int) -> Unit,
    onRunCompress: () -> Unit,
    onShareResult: () -> Unit,
    onSaveResultToUri: (Uri) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()

    BackHandler { onBack() }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickPdfUri(uri)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSaveResultToUri(uri)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Hedef Boyutlu PDF Paketleyici",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "2 MB / 5 MB / 10 MB hedefi veya önce-sonra optimizasyon",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_compressor_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                if (state.sourcePdfPath == null && !state.isLoadingSource) {
                    item(key = "empty_compressor") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Compress,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Text(
                                    text = "PDF Dosyasını Küçültün",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Büyük boyutlu bir PDF seçin; kalite seviyesini ayarlayıp önce/sonra boyutu ve görüntü netliğini yan yana karşılaştırın.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        safeLaunchActivityResult(
                                            context = context,
                                            launcher = openPdfLauncher,
                                            input = arrayOf("application/pdf"),
                                            source = "PDF Sıkıştırıcı Dosya Seçici"
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_compressor_pick_button")
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cihazdan PDF Seç")
                                }
                            }
                        }
                    }
                }

                if (state.isLoadingSource) {
                    item(key = "loading_src") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Text("PDF inceleniyor…", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }

                if (state.errorMessage != null) {
                    item(key = "compressor_error") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                if (state.sourcePdfPath != null) {
                    item(key = "src_info") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.sourceDisplayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${state.pageCount} sayfa • Orijinal: ${DocumentImageProcessor.formatBytes(state.originalSizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        safeLaunchActivityResult(
                                            context = context,
                                            launcher = openPdfLauncher,
                                            input = arrayOf("application/pdf"),
                                            source = "PDF Sıkıştırıcı Dosya Değiştir"
                                        )
                                    },
                                    modifier = Modifier.testTag("pdf_compressor_change_button")
                                ) {
                                    Text("Değiştir")
                                }
                            }
                        }
                    }

                    // Compression settings
                    item(key = "compress_settings") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val useCasePresets = remember { buildPdfCompressionUseCasePresets() }
                                Text(
                                    text = "Tek Dokunuş Profiller",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    useCasePresets.forEach { preset ->
                                        val isActive = state.targetPreset == preset.targetPreset &&
                                            state.grayscale == preset.grayscale &&
                                            (preset.targetPreset != PdfTargetSizePreset.NONE ||
                                                (state.level == preset.level && state.customJpegQuality == preset.jpegQuality))
                                        FilterChip(
                                            selected = isActive,
                                            onClick = {
                                                onSelectTargetPreset(preset.targetPreset)
                                                if (preset.targetPreset != PdfTargetSizePreset.NONE) {
                                                    onCustomTargetMbChange(preset.customTargetMb)
                                                } else {
                                                    onSelectLevel(preset.level)
                                                    onQualityChange(preset.jpegQuality)
                                                }
                                                onToggleGrayscale(preset.grayscale)
                                            },
                                            label = { Text(preset.label) },
                                            modifier = Modifier.testTag("pdf_compress_usecase_${preset.id}")
                                        )
                                    }
                                }
                                Text(
                                    text = "Hedef Boyut Limiti (E-posta / Portal)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    PdfTargetSizePreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = state.targetPreset == preset,
                                            onClick = { onSelectTargetPreset(preset) },
                                            label = { Text(preset.label) },
                                            modifier = Modifier.testTag("pdf_compress_target_${preset.key.lowercase()}")
                                        )
                                    }
                                }

                                if (state.targetPreset != PdfTargetSizePreset.NONE) {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Hedef Üst Sınır", style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                text = String.format(Locale.US, "%.1f MB altı", state.customTargetMb),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Slider(
                                            value = state.customTargetMb,
                                            onValueChange = onCustomTargetMbChange,
                                            valueRange = 0.5f..15.0f,
                                            modifier = Modifier.testTag("pdf_compress_target_mb_slider")
                                        )
                                        Text(
                                            text = "Sayfa çözünürlüğü ve JPEG kalitesi hedef boyutun altına inene kadar otomatik optimize edilir.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Sıkıştırma Seviyesi",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        PdfCompressLevel.entries.forEach { level ->
                                            FilterChip(
                                                selected = state.level == level,
                                                onClick = { onSelectLevel(level) },
                                                label = { Text(level.label) },
                                                modifier = Modifier.testTag("pdf_compress_level_${level.key.lowercase()}")
                                            )
                                        }
                                    }
                                    Text(
                                        text = state.level.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Görsel Kalitesi", style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                text = "%${state.customJpegQuality}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Slider(
                                            value = state.customJpegQuality.toFloat(),
                                            onValueChange = { onQualityChange(it.roundToInt()) },
                                            valueRange = 25f..90f,
                                            modifier = Modifier.testTag("pdf_compress_quality_slider")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Gri Tonlamaya Çevir", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Renkli evraklarda boyutu ek olarak düşürür",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.grayscale,
                                        onCheckedChange = onToggleGrayscale,
                                        modifier = Modifier.testTag("pdf_compress_grayscale_switch")
                                    )
                                }

                                val recommendedTip = recommendPdfCompressionTip(
                                    originalBytes = state.originalSizeBytes,
                                    targetPreset = state.targetPreset,
                                    customTargetMb = state.customTargetMb,
                                    grayscale = state.grayscale
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_compress_tip_card")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lightbulb,
                                            contentDescription = "Öneri",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = recommendedTip,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }

                                val liveEstimate = remember(
                                    state.originalSizeBytes,
                                    state.level,
                                    state.customJpegQuality,
                                    state.targetPreset,
                                    state.customTargetMb,
                                    state.grayscale
                                ) {
                                    estimateCompressedPdfSize(
                                        originalBytes = state.originalSizeBytes,
                                        level = state.level,
                                        customJpegQuality = state.customJpegQuality,
                                        targetPreset = state.targetPreset,
                                        customTargetMb = state.customTargetMb,
                                        grayscale = state.grayscale
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_compress_live_estimate_bar")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Orijinal: ${formatPdfBytes(state.originalSizeBytes)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = liveEstimate.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Button(
                                    onClick = onRunCompress,
                                    enabled = !state.isCompressing,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_compress_run_button")
                                ) {
                                    if (state.isCompressing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Sıkıştırılıyor…")
                                    } else {
                                        Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Küçült ve Karşılaştır")
                                    }
                                }
                            }
                        }
                    }

                    // Before / After Comparison Card
                    val compressedFile = state.compressedFile
                    if (compressedFile != null) {
                        val stats = computePdfCompressionStats(
                            originalBytes = state.originalSizeBytes,
                            compressedBytes = state.compressedSizeBytes,
                            targetPreset = state.targetPreset,
                            customTargetMb = state.customTargetMb,
                            overrideTargetBytes = state.lastTargetBytes.takeIf { it > 0L }
                        )
                        val savedBytes = stats.savedBytes
                        val summaryText = formatPdfCompressionSummary(
                            displayName = state.sourceDisplayName,
                            pageCount = state.pageCount,
                            originalBytes = state.originalSizeBytes,
                            compressedBytes = state.compressedSizeBytes,
                            targetPreset = state.targetPreset,
                            customTargetMb = state.customTargetMb,
                            appliedQuality = state.appliedQuality,
                            overrideTargetBytes = state.lastTargetBytes.takeIf { it > 0L }
                        )

                        item(key = "before_after_card") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pdf_compress_result_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Önce / Sonra Sonuç",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = if (stats.didShrink) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.testTag("pdf_compress_status_badge")
                                        ) {
                                            Text(
                                                text = stats.statusBadge,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (stats.didShrink) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("Önce", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = DocumentImageProcessor.formatBytes(state.originalSizeBytes),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("Sonra", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                Text(
                                                    text = DocumentImageProcessor.formatBytes(state.compressedSizeBytes),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }

                                    if (stats.targetBytes > 0L) {
                                        val hitTarget = stats.metTarget == true
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (hitTarget) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("pdf_compress_target_badge")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (hitTarget) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                                    contentDescription = null,
                                                    tint = if (hitTarget) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = if (hitTarget) {
                                                        "Hedef tutturuldu (${DocumentImageProcessor.formatBytes(stats.targetBytes)} altı) • Kalite %${state.appliedQuality}"
                                                    } else {
                                                        "Hedefin üzerinde kaldı (${DocumentImageProcessor.formatBytes(state.compressedSizeBytes)} / ${DocumentImageProcessor.formatBytes(stats.targetBytes)}) • Kalite %${state.appliedQuality}"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (hitTarget) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    }
                                    if (savedBytes > 0L) {
                                        Text(
                                            text = "Toplam kazanılan alan: ${DocumentImageProcessor.formatBytes(savedBytes)} (${state.pageCount} sayfa)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = "Dosya boyutu küçülmedi. Gri Tonlama açmayı veya daha düşük bir hedef boyut seçmeyi deneyin.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Side-by-side zoomable preview of page 1 for inspecting fine-print sharpness
                                    if (!state.beforePreviewPath.isNullOrBlank() && !state.afterPreviewPath.isNullOrBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("Orijinal (Sayfa 1)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                                ZoomableDocumentContainer(
                                                    resetKey = state.beforePreviewPath,
                                                    maxScale = 4.5f,
                                                    doubleTapScale = 2.5f,
                                                    showZoomControlsOverlay = true,
                                                    showIdleFinePrintChip = false,
                                                    testTagPrefix = "pdf_compress_before_zoom",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(0.74f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color.White)
                                                ) {
                                                    AsyncImage(
                                                        model = File(state.beforePreviewPath),
                                                        contentDescription = "Orijinal önizleme",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text("Küçültülmüş (Sayfa 1)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                                ZoomableDocumentContainer(
                                                    resetKey = state.afterPreviewPath,
                                                    maxScale = 4.5f,
                                                    doubleTapScale = 2.5f,
                                                    showZoomControlsOverlay = true,
                                                    showIdleFinePrintChip = false,
                                                    testTagPrefix = "pdf_compress_after_zoom",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(0.74f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color.White)
                                                ) {
                                                    AsyncImage(
                                                        model = File(state.afterPreviewPath),
                                                        contentDescription = "Küçültülmüş önizleme",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    safeCopyPlainText(
                                                        context = context,
                                                        clipboard = clipboard,
                                                        label = "PDF Sıkıştırma Özeti",
                                                        text = summaryText,
                                                        source = "PDF Sıkıştırma Özeti Kopyala",
                                                        onSuccess = {
                                                            Toast.makeText(context, "Sıkıştırma özeti kopyalandı.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_compress_copy_summary_button")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Özeti Kopyala")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                safeSharePlainText(
                                                    context = context,
                                                    subject = "PDF Sıkıştırma Özeti — ${state.sourceDisplayName}",
                                                    text = summaryText,
                                                    chooserTitle = "Sıkıştırma Özetini Paylaş",
                                                    source = "PDF Sıkıştırma Özeti Paylaş"
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_compress_share_summary_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Özeti Paylaş")
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                safeOpenPdfFile(
                                                    context = context,
                                                    file = compressedFile,
                                                    source = "Küçültülmüş PDF Aç"
                                                )
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_compress_open_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Aç")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val suggested = sanitizeCompressedPdfBaseName(state.sourceDisplayName) + "_kucultuldu.pdf"
                                                safeLaunchActivityResult(
                                                    context = context,
                                                    launcher = savePdfLauncher,
                                                    input = suggested,
                                                    source = "Küçültülmüş PDF Kaydet",
                                                    fallbackMessage = "Dosya kaydetme ekranı açılamadı."
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_compress_save_button")
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Kaydet")
                                        }
                                        Button(
                                            onClick = onShareResult,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_compress_share_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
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
}
