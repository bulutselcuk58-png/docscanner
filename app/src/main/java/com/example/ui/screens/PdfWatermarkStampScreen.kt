package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.scanner.PdfBatesPosition
import com.example.scanner.PdfStampPosition
import com.example.scanner.PdfWatermarkStampConfig
import com.example.scanner.PdfWatermarkStampHelper
import com.example.viewmodel.PdfWatermarkUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfWatermarkStampScreen(
    state: PdfWatermarkUiState,
    onBack: () -> Unit,
    onPickPdfUri: (Uri) -> Unit,
    onConfigChange: (PdfWatermarkStampConfig) -> Unit,
    onExportAndShare: () -> Unit,
    onSaveToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val accent = Color(0xFFB91C1C)
    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickPdfUri(uri)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onSaveToUri(uri)
    }

    val watermarkPresets = listOf("GİZLİDİR", "TASLAK", "KOPYA", "ONAYLANDI", "İPTAL", "GİZLİ • {TARIH}")
    val stampPresets = listOf("ONAYLANDI", "ARŞİV KOPYASI", "ASLI GİBİDİR", "ÖDENDİ", "GİZLİ", "TASLAK", "İPTAL")
    val dynamicTokens = listOf("{TARIH}", "{SAAT}", "{SAYFA}", "{TOPLAM}")
    val colorOptions = listOf(
        0xFFB91C1C to "Kırmızı",
        0xFF1D4ED8 to "Lacivert",
        0xFF0F766E to "Yeşil",
        0xFF334155 to "Koyu Gri"
    )
    val now = remember { Date() }
    val trLocale = remember { Locale("tr", "TR") }
    val stampPreviewDate = remember(state.config.includeTimeInStamp) {
        val pattern = if (state.config.includeTimeInStamp) "dd.MM.yyyy HH:mm" else "dd.MM.yyyy"
        SimpleDateFormat(pattern, trLocale).format(now)
    }
    val resolvedWmPreview = remember(state.config.watermarkText, state.pageCount, state.displayName) {
        PdfWatermarkStampHelper.resolveDynamicTokens(
            template = state.config.watermarkText.trim(),
            pageNumber = 1,
            totalPages = state.pageCount.coerceAtLeast(1),
            fileName = state.displayName,
            now = now
        )
    }
    val resolvedStampPreview = remember(state.config.stampText, state.pageCount, state.displayName) {
        PdfWatermarkStampHelper.resolveDynamicTokens(
            template = state.config.stampText.trim(),
            pageNumber = 1,
            totalPages = state.pageCount.coerceAtLeast(1),
            fileName = state.displayName,
            now = now
        ).uppercase(trLocale)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "PDF Filigran & Onay Kaşeleri",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.displayName.isNotBlank()) {
                            Text(
                                text = "${state.displayName} • ${state.pageCount} sayfa",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_wm_back_button")
                    ) {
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
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(accent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.BrandingWatermark, contentDescription = null, tint = accent)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.sourcePdfPath != null) state.displayName else "Hedef PDF Dosyası",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (state.sourcePdfPath != null) {
                                            "${state.pageCount} sayfa • ${(state.sizeBytes / 1024L).coerceAtLeast(1L)} KB"
                                        } else {
                                            "Cihazdan herhangi bir PDF seçin"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                                    enabled = !state.isLoadingSource && !state.isExporting,
                                    modifier = Modifier.testTag("pdf_wm_pick_button")
                                ) {
                                    if (state.isLoadingSource) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    } else {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (state.sourcePdfPath == null) "PDF Seç" else "Değiştir")
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Dynamic Page Preview
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Canlı Önizleme (Sayfa 1)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (state.config.repeatTiledWatermark) "Döşeme" else "${state.config.watermarkAngleDeg.toInt()}°",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            val wmColor = Color(state.config.watermarkColorArgb)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White,
                                shadowElevation = 2.dp,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .aspectRatio(0.76f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .testTag("pdf_wm_live_preview")
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                    // Simulated document text lines
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(top = 26.dp, bottom = 22.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(0.85f, 0.96f, 0.72f, 0.92f, 0.88f, 0.6f, 0.94f).forEach { w ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(w)
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0xFFE2E8F0))
                                            )
                                        }
                                    }

                                    // Dynamic Watermark Overlay
                                    if (resolvedWmPreview.isNotBlank()) {
                                        if (state.config.repeatTiledWatermark) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceEvenly
                                            ) {
                                                repeat(3) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceAround
                                                    ) {
                                                        repeat(2) {
                                                            Text(
                                                                text = resolvedWmPreview.take(14),
                                                                color = wmColor.copy(alpha = state.config.watermarkOpacity),
                                                                fontSize = 8.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                modifier = Modifier.graphicsLayer {
                                                                    rotationZ = -state.config.watermarkAngleDeg
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = resolvedWmPreview,
                                                color = wmColor.copy(alpha = state.config.watermarkOpacity),
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .graphicsLayer {
                                                        rotationZ = -state.config.watermarkAngleDeg
                                                    }
                                            )
                                        }
                                    }

                                    // Official Stamp Badge Overlay
                                    if (state.config.includeStampBadge && resolvedStampPreview.isNotBlank()) {
                                        val stampAlign = when (state.config.stampPosition) {
                                            PdfStampPosition.TOP_RIGHT -> Alignment.TopEnd
                                            PdfStampPosition.TOP_LEFT -> Alignment.TopStart
                                            PdfStampPosition.BOTTOM_LEFT -> Alignment.BottomStart
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(stampAlign)
                                                .padding(bottom = if (state.config.stampPosition == PdfStampPosition.BOTTOM_LEFT) 14.dp else 0.dp)
                                                .border(1.4.dp, wmColor.copy(alpha = 0.88f), RoundedCornerShape(3.dp))
                                                .padding(1.5.dp)
                                                .border(0.6.dp, wmColor.copy(alpha = 0.88f), RoundedCornerShape(2.dp))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = resolvedStampPreview.take(16),
                                                    color = wmColor.copy(alpha = 0.92f),
                                                    fontSize = 6.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1
                                                )
                                                if (state.config.includeDateInStamp) {
                                                    HorizontalDivider(
                                                        color = wmColor.copy(alpha = 0.55f),
                                                        thickness = 0.5.dp,
                                                        modifier = Modifier.width(42.dp).padding(vertical = 1.dp)
                                                    )
                                                    Text(
                                                        text = stampPreviewDate,
                                                        color = wmColor.copy(alpha = 0.88f),
                                                        fontSize = 5.5.sp,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Page / Bates number preview
                                    if (state.config.includePageNumbers) {
                                        val numAlign = when (state.config.pageNumPosition) {
                                            PdfBatesPosition.BOTTOM_CENTER -> Alignment.BottomCenter
                                            PdfBatesPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                                            PdfBatesPosition.TOP_RIGHT -> {
                                                if (state.config.includeStampBadge && state.config.stampPosition == PdfStampPosition.TOP_RIGHT) {
                                                    Alignment.TopStart
                                                } else Alignment.TopEnd
                                            }
                                        }
                                        val batesLabel = if (state.config.batesPrefix.isNotBlank()) {
                                            "${state.config.batesPrefix.trim()}-0001"
                                        } else {
                                            "Sayfa 1 / ${state.pageCount.coerceAtLeast(1)}"
                                        }
                                        Text(
                                            text = batesLabel,
                                            color = Color(0xFF334155),
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.align(numAlign)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                // Dynamic Watermark Settings
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Dinamik Filigran",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                watermarkPresets.forEach { preset ->
                                    FilterChip(
                                        selected = state.config.watermarkText == preset,
                                        onClick = { onConfigChange(state.config.copy(watermarkText = preset)) },
                                        label = { Text(preset) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = state.config.watermarkText,
                                onValueChange = { onConfigChange(state.config.copy(watermarkText = it.take(40))) },
                                label = { Text("Filigran Metni (boş bırakılırsa eklenmez)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pdf_wm_text_input")
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                dynamicTokens.forEach { token ->
                                    AssistChip(
                                        onClick = {
                                            val current = state.config.watermarkText
                                            val next = if (current.isBlank()) token else "$current $token"
                                            onConfigChange(state.config.copy(watermarkText = next.take(40)))
                                        },
                                        label = { Text("+ $token", style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("pdf_wm_token_${token.trim('{', '}').lowercase()}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Tekrarlı (döşeme) güvenlik deseni", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = state.config.repeatTiledWatermark,
                                    onCheckedChange = { onConfigChange(state.config.copy(repeatTiledWatermark = it)) },
                                    modifier = Modifier.testTag("pdf_wm_tiled_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Renk", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    colorOptions.forEach { (argb, name) ->
                                        val selected = state.config.watermarkColorArgb == argb
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { onConfigChange(state.config.copy(watermarkColorArgb = argb)) }
                                                .testTag("pdf_wm_color_$name"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (selected) 30.dp else 24.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(argb))
                                                    .border(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White,
                                                        shape = CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Şeffaflık", style = MaterialTheme.typography.labelMedium)
                                    Text("${(state.config.watermarkOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                }
                                Slider(
                                    value = state.config.watermarkOpacity,
                                    onValueChange = { onConfigChange(state.config.copy(watermarkOpacity = it)) },
                                    valueRange = 0.12f..0.65f
                                )
                            }

                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Eğim Açısı", style = MaterialTheme.typography.labelMedium)
                                    Text("${state.config.watermarkAngleDeg.toInt()}°", style = MaterialTheme.typography.labelMedium)
                                }
                                Slider(
                                    value = state.config.watermarkAngleDeg,
                                    onValueChange = { onConfigChange(state.config.copy(watermarkAngleDeg = it)) },
                                    valueRange = 0f..60f
                                )
                            }
                        }
                    }
                }

                // Official Approval / Date Stamp Badge
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Onay Kaşesi & Tarih Damgası", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = state.config.includeStampBadge,
                                    onCheckedChange = { onConfigChange(state.config.copy(includeStampBadge = it)) },
                                    modifier = Modifier.testTag("pdf_wm_stamp_switch")
                                )
                            }
                            if (state.config.includeStampBadge) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    stampPresets.forEach { preset ->
                                        FilterChip(
                                            selected = state.config.stampText.equals(preset, ignoreCase = true),
                                            onClick = { onConfigChange(state.config.copy(stampText = preset)) },
                                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = state.config.stampText,
                                    onValueChange = { onConfigChange(state.config.copy(stampText = it.take(28))) },
                                    label = { Text("Kaşe Metni (Örn: ONAYLANDI)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_wm_stamp_input")
                                )
                                Text("Kaşe Konumu", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    PdfStampPosition.entries.forEachIndexed { idx, pos ->
                                        SegmentedButton(
                                            selected = state.config.stampPosition == pos,
                                            onClick = { onConfigChange(state.config.copy(stampPosition = pos)) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = idx,
                                                count = PdfStampPosition.entries.size
                                            )
                                        ) {
                                            Text(pos.label, maxLines = 1)
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Kaşeye bugünün tarihini ekle", style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = state.config.includeDateInStamp,
                                        onCheckedChange = { onConfigChange(state.config.copy(includeDateInStamp = it)) }
                                    )
                                }
                                if (state.config.includeDateInStamp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Saati de göster (SS:DD)", style = MaterialTheme.typography.bodyMedium)
                                        Switch(
                                            checked = state.config.includeTimeInStamp,
                                            onCheckedChange = { onConfigChange(state.config.copy(includeTimeInStamp = it)) },
                                            modifier = Modifier.testTag("pdf_wm_stamp_time_switch")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Page / Bates Numbering & Export
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Sayfa & Bates Numaralandırma", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = state.config.includePageNumbers,
                                    onCheckedChange = { onConfigChange(state.config.copy(includePageNumbers = it)) },
                                    modifier = Modifier.testTag("pdf_wm_bates_switch")
                                )
                            }
                            if (state.config.includePageNumbers) {
                                OutlinedTextField(
                                    value = state.config.batesPrefix,
                                    onValueChange = { onConfigChange(state.config.copy(batesPrefix = it.take(16))) },
                                    label = { Text("Bates Ön Eki (isteğe bağlı, Örn: DOSYA)") },
                                    placeholder = { Text("Boş bırakılırsa 'Sayfa 1 / N' yazar") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_wm_bates_prefix_input")
                                )
                                Text("Konum", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    PdfBatesPosition.entries.forEachIndexed { idx, pos ->
                                        SegmentedButton(
                                            selected = state.config.pageNumPosition == pos,
                                            onClick = { onConfigChange(state.config.copy(pageNumPosition = pos)) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = idx,
                                                count = PdfBatesPosition.entries.size
                                            )
                                        ) {
                                            Text(pos.label, maxLines = 1)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onExportAndShare,
                                    enabled = state.sourcePdfPath != null && !state.isExporting,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pdf_wm_share_button")
                                ) {
                                    if (state.isExporting) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    } else {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text("Uygula & Paylaş")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val clean = state.displayName.removeSuffix(".pdf").ifBlank { "Belge" }
                                        savePdfLauncher.launch("${clean}_Damgali.pdf")
                                    },
                                    enabled = state.sourcePdfPath != null && !state.isExporting,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pdf_wm_save_button")
                                ) {
                                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PDF Kaydet")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
