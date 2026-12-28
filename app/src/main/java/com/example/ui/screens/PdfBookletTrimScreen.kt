package com.example.ui.screens

import android.net.Uri
import android.text.format.Formatter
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.safeLaunchActivityResult
import com.example.scanner.PdfBookletBindingEdge
import com.example.scanner.PdfBookletPrintOrder
import com.example.scanner.PdfBookletTrimConfig
import com.example.scanner.PdfBookletTrimHelper
import com.example.viewmodel.PdfBookletTrimUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfBookletTrimScreen(
    state: PdfBookletTrimUiState,
    onBack: () -> Unit,
    onPickPdfUri: (Uri) -> Unit,
    onConfigChange: (PdfBookletTrimConfig) -> Unit,
    onExportAndShare: () -> Unit,
    onSaveToUri: (Uri) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary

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

    val (physicalSheets, outputPages) = remember(state.pageCount, state.config.printOrder) {
        PdfBookletTrimHelper.calculateSheetMetrics(state.pageCount, state.config.printOrder)
    }
    val previewSpreads = remember(state.pageCount, state.config.printOrder, state.config.bindingEdge) {
        PdfBookletTrimHelper.computeBookletSpreads(
            pageCount = state.pageCount,
            printOrder = state.config.printOrder,
            bindingEdge = state.config.bindingEdge
        )
    }
    val isBookletMode = state.config.printOrder != PdfBookletPrintOrder.TRIM_ONLY_SINGLE

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_booklet_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Kenar Kırpma & Kitapçık",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Beyaz boşlukları kırp, yazdırılabilir A4 kitapçık diz",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            safeLaunchActivityResult(
                                context = context,
                                launcher = openPdfLauncher,
                                input = arrayOf("application/pdf"),
                                source = "Kitapçık PDF Seçimi",
                                fallbackMessage = "PDF seçici açılamadı."
                            )
                        },
                        modifier = Modifier.testTag("pdf_booklet_pick_action")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = "PDF Seç")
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
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = accent)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.sourceName.ifBlank { "PDF Dosyası Seçilmedi" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.pageCount > 0) {
                                        val sizeStr = Formatter.formatShortFileSize(context, state.sourceSizeBytes)
                                        "${state.pageCount} sayfa • $sizeStr"
                                    } else {
                                        "Kenar boşluklarını temizleyin ve A4 ortadan katlamalı kitapçık hazırlayın"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (state.pageCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isBookletMode) {
                                            "${state.pageCount} sayfa → $physicalSheets A4 yaprak ($outputPages baskı yüzü)"
                                        } else {
                                            "${state.pageCount} sayfa → $outputPages kırpılmış A4"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = openPdfLauncher,
                                    input = arrayOf("application/pdf"),
                                    source = "Kitapçık PDF Seçimi",
                                    fallbackMessage = "PDF seçici açılamadı."
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pdf_booklet_choose_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.sourcePdfPath == null) "Cihazdan PDF Seç" else "Farklı PDF Seç")
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            state.errorMessage?.let { err ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (state.sourcePdfPath != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isBookletMode) "Canlı Kitapçık Ön Yüz Önizlemesi" else "Kırpılmış A4 Sayfa Şeması",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val firstSpread = previewSpreads.firstOrNull()
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isBookletMode) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        shadowElevation = 2.dp,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .width(232.dp)
                                            .aspectRatio(1.414f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BookletPreviewSlot(
                                                pageZeroBased = firstSpread?.leftPageZeroBased,
                                                trimActive = state.config.autoTrimWhiteMargins || state.config.manualTrimPercent > 0,
                                                accent = accent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                            if (state.config.drawFoldGuide) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.dp)
                                                        .fillMaxHeight()
                                                        .background(accent.copy(alpha = 0.55f))
                                                )
                                            }
                                            BookletPreviewSlot(
                                                pageZeroBased = firstSpread?.rightPageZeroBased,
                                                trimActive = state.config.autoTrimWhiteMargins || state.config.manualTrimPercent > 0,
                                                accent = accent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        shadowElevation = 2.dp,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .width(136.dp)
                                            .aspectRatio(0.707f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(10.dp)
                                        ) {
                                            BookletPreviewSlot(
                                                pageZeroBased = 0,
                                                trimActive = state.config.autoTrimWhiteMargins || state.config.manualTrimPercent > 0,
                                                accent = accent,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                            if (isBookletMode && previewSpreads.isNotEmpty()) {
                                val firstDesc = previewSpreads.take(2).joinToString("  |  ") { sp ->
                                    val l = sp.leftPageZeroBased?.let { "S.${it + 1}" } ?: "Boş"
                                    val r = sp.rightPageZeroBased?.let { "S.${it + 1}" } ?: "Boş"
                                    "${if (sp.isFront) "Ön" else "Arka"}: $l-$r"
                                }
                                Text(
                                    text = "1. Yaprak → $firstDesc",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Margin Trim Settings Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Crop, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Text("Sayfa Kenar Boşluğu Kırpma", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Otomatik Beyaz Kenar Algıla & Kırp", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Gereksiz boş kenarları kırpıp metni daha büyük basar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = state.config.autoTrimWhiteMargins,
                                    onCheckedChange = { onConfigChange(state.config.copy(autoTrimWhiteMargins = it)) },
                                    modifier = Modifier.testTag("pdf_booklet_autotrim_switch")
                                )
                            }

                            Text("Ek Manuel Kenar Kırpma Oranı", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 5, 10, 15, 20).forEach { pct ->
                                    FilterChip(
                                        selected = state.config.manualTrimPercent == pct,
                                        onClick = { onConfigChange(state.config.copy(manualTrimPercent = pct)) },
                                        label = { Text(if (pct == 0) "Yok (%0)" else "%$pct") },
                                        modifier = Modifier.testTag("pdf_booklet_trim_pct_$pct")
                                    )
                                }
                            }
                        }
                    }
                }

                // Booklet Print Order & Binding Settings Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Kitapçık Dizim & Yazdırma Modu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PdfBookletPrintOrder.entries.forEach { order ->
                                    FilterChip(
                                        selected = state.config.printOrder == order,
                                        onClick = { onConfigChange(state.config.copy(printOrder = order)) },
                                        label = { Text(order.label) },
                                        modifier = Modifier.testTag("pdf_booklet_order_${order.key.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = state.config.printOrder.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (isBookletMode) {
                                Text("Cilt / Katlama Yönü", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PdfBookletBindingEdge.entries.forEach { edge ->
                                        FilterChip(
                                            selected = state.config.bindingEdge == edge,
                                            onClick = { onConfigChange(state.config.copy(bindingEdge = edge)) },
                                            label = { Text(edge.label) },
                                            modifier = Modifier.testTag("pdf_booklet_binding_${edge.key.lowercase()}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Orta Katlama Kılavuz Çizgisi", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Sayfa ortasına ince kesik katlama/zımba çizgisi basar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = state.config.drawFoldGuide,
                                        onCheckedChange = { onConfigChange(state.config.copy(drawFoldGuide = it)) },
                                        modifier = Modifier.testTag("pdf_booklet_fold_guide_switch")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Alt Sayfa Numaraları", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Her sayfa altına sıra ve yaprak bilgisi ekler", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = state.config.includePageNumbers,
                                    onCheckedChange = { onConfigChange(state.config.copy(includePageNumbers = it)) },
                                    modifier = Modifier.testTag("pdf_booklet_page_nums_switch")
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportAndShare,
                            enabled = !state.isExporting,
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .testTag("pdf_booklet_export_share_button")
                        ) {
                            if (state.isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    state.isExporting -> "Hazırlanıyor…"
                                    isBookletMode -> "Kitapçık Yap & Paylaş"
                                    else -> "Kırp & Paylaş"
                                }
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val base = state.sourceName.removeSuffix(".pdf").ifBlank { "Belge" }
                                val suf = if (isBookletMode) "Kitapcik" else "Kirpilmis"
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = savePdfLauncher,
                                    input = "${base}_${suf}.pdf",
                                    source = "Kitapçık PDF Kaydetme",
                                    fallbackMessage = "PDF kaydetme penceresi açılamadı."
                                )
                            },
                            enabled = !state.isExporting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pdf_booklet_save_button")
                        ) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kaydet")
                        }
                    }
                }

                state.lastExportedFile?.let { file ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.lastSummaryText.ifBlank { "PDF Hazır" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = "${file.name} (${Formatter.formatShortFileSize(context, state.lastExportedSizeBytes)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookletPreviewSlot(
    pageZeroBased: Int?,
    trimActive: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = if (pageZeroBased != null) accent.copy(alpha = if (trimActive) 0.16f else 0.08f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (trimActive && pageZeroBased != null) 1.5.dp else 1.dp,
            color = if (pageZeroBased != null) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (pageZeroBased != null) "S.${pageZeroBased + 1}" else "Boş",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (pageZeroBased != null) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (trimActive && pageZeroBased != null) {
                    Text(
                        text = "Kırpılı",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}
