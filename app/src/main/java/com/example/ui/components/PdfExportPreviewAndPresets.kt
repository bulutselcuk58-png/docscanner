package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Toc
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.PageNumberPosition
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfExportOptions
import com.example.scanner.PdfExporter
import com.example.scanner.PdfFilenameTemplate
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.PdfPageSize
import com.example.scanner.QuickSharePreset
import com.example.scanner.SavedPdfExportProfile
import com.example.scanner.WatermarkStyle
import com.example.scanner.formatPdfExportFilename
import com.example.security.VaultSecurityManager
import com.example.ui.theme.CheckerTileLight
import com.example.ui.theme.OpticalTealLight
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.PaperSheetInkDark
import com.example.ui.theme.PaperSheetInkMedium
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

enum class PdfPreviewMode(val label: String) {
    CONTENT("Sayfa"),
    COVER("Kapak"),
    TOC("İçindekiler")
}

internal fun resolveAvailablePreviewModes(options: PdfExportOptions): List<PdfPreviewMode> =
    buildList {
        if (options.includeCoverPage) add(PdfPreviewMode.COVER)
        if (options.includeTableOfContents) add(PdfPreviewMode.TOC)
        add(PdfPreviewMode.CONTENT)
    }

internal fun resolveEffectivePreviewMode(
    requested: PdfPreviewMode,
    options: PdfExportOptions
): PdfPreviewMode = when (requested) {
    PdfPreviewMode.COVER -> if (options.includeCoverPage) PdfPreviewMode.COVER else PdfPreviewMode.CONTENT
    PdfPreviewMode.TOC -> if (options.includeTableOfContents) PdfPreviewMode.TOC else PdfPreviewMode.CONTENT
    PdfPreviewMode.CONTENT -> PdfPreviewMode.CONTENT
}

internal fun estimateTotalPdfOutputSheets(
    contentPages: Int,
    options: PdfExportOptions
): Int {
    val safePages = contentPages.coerceAtLeast(1)
    val perSheet = options.layoutMode.pagesPerSheet.coerceAtLeast(1)
    val contentSheets = ceil(safePages / perSheet.toDouble()).toInt().coerceAtLeast(1)
    val extraCover = if (options.includeCoverPage) 1 else 0
    val extraToc = if (options.includeTableOfContents) 1 else 0
    return extraCover + extraToc + contentSheets
}

internal fun computeLiveWatermarkAlpha(
    opacity: Float,
    style: WatermarkStyle
): Float = when (style) {
    WatermarkStyle.FOOTER_BANNER -> (opacity * 1.3f).coerceIn(0.18f, 0.72f)
    WatermarkStyle.DIAGONAL_SINGLE,
    WatermarkStyle.DIAGONAL_TILED -> opacity.coerceIn(0.10f, 0.70f)
}

@Composable
internal fun PdfTopQualityBar(
    imagePaths: List<String>,
    options: PdfExportOptions,
    onUpdateOptions: (PdfExportOptions) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .testTag("pdf_top_quality_selector"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PdfCompressionPreset.entries.forEach { preset ->
            val selected = !options.targetSizeEnabled && preset == options.compression
            val presetEst = remember(imagePaths, preset, options.grayscaleOptimization, options.layoutMode) {
                PdfExporter.estimatePdfSizeBytes(
                    imagePaths,
                    PdfExportOptions(
                        compression = preset,
                        customQualityPercent = preset.jpegQuality,
                        grayscaleOptimization = options.grayscaleOptimization,
                        layoutMode = options.layoutMode
                    )
                )
            }
            Surface(
                onClick = {
                    onUpdateOptions(
                        options.copy(
                            compression = preset,
                            customQualityPercent = preset.jpegQuality,
                            targetSizeEnabled = false
                        )
                    )
                },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pdf_top_preset_${preset.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = when (preset) {
                            PdfCompressionPreset.COMPACT -> "Küçük"
                            PdfCompressionPreset.BALANCED -> "Dengeli"
                            PdfCompressionPreset.HIGH -> "Yüksek"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "≈ ${DocumentImageProcessor.formatBytes(presetEst)}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun PdfMiniPreviewCard(
    pagePaths: List<String>,
    totalPages: Int,
    rawBytes: Long,
    estimatedBytes: Long,
    savingsPercent: Int,
    options: PdfExportOptions,
    onUpdateOptions: (PdfExportOptions) -> Unit,
    documentTitle: String = "Belge",
    documentCategory: DocumentCategory = DocumentCategory.OTHER,
    hasOcrText: Boolean = false
) {
    val ratio = when {
        options.layoutMode != PdfPageLayoutMode.SINGLE && options.pageSize == PdfPageSize.LETTER -> 0.773f
        options.layoutMode != PdfPageLayoutMode.SINGLE -> 0.707f
        options.pageSize == PdfPageSize.A4 -> 0.707f
        options.pageSize == PdfPageSize.LETTER -> 0.773f
        else -> 0.75f
    }
    val grayscaleFilter = remember(options.grayscaleOptimization) {
        if (options.grayscaleOptimization) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else null
    }
    val activeWm = if (options.watermarkEnabled) options.watermarkText.trim().uppercase() else ""
    val perSheet = options.layoutMode.pagesPerSheet.coerceAtLeast(1)
    val contentSheetCount = ceil(totalPages.coerceAtLeast(1) / perSheet.toDouble())
        .toInt()
        .coerceAtLeast(1)
    val totalOutputSheets = estimateTotalPdfOutputSheets(totalPages, options)
    var previewSheetIndex by remember(pagePaths.size, options.layoutMode) { mutableIntStateOf(0) }
    val safeSheetIndex = previewSheetIndex.coerceIn(0, contentSheetCount - 1)
    val pageOffset = safeSheetIndex * perSheet

    var requestedPreviewMode by remember { mutableStateOf(PdfPreviewMode.CONTENT) }
    val previewMode = resolveEffectivePreviewMode(requestedPreviewMode, options)
    val availableModes = resolveAvailablePreviewModes(options)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live miniature PDF sheet (Cover / TOC / Content + Watermark + Page Number)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(0.8.dp, OutlineLight),
                    modifier = Modifier
                        .width(84.dp)
                        .aspectRatio(ratio)
                        .testTag("pdf_live_preview_sheet")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (previewMode) {
                            PdfPreviewMode.COVER -> {
                                MiniCoverPreviewSheet(
                                    title = documentTitle,
                                    categoryLabel = documentCategory.label,
                                    totalPages = totalPages,
                                    options = options
                                )
                            }
                            PdfPreviewMode.TOC -> {
                                MiniTocPreviewSheet(
                                    totalPages = totalPages,
                                    hasCover = options.includeCoverPage,
                                    perSheet = perSheet
                                )
                            }
                            PdfPreviewMode.CONTENT -> {
                                MiniContentPreviewSheet(
                                    pagePaths = pagePaths,
                                    pageOffset = pageOffset,
                                    grayscaleFilter = grayscaleFilter,
                                    activeWm = activeWm,
                                    options = options
                                )
                            }
                        }

                        if (activeWm.isNotBlank()) {
                            LiveWatermarkOverlay(
                                text = activeWm,
                                style = options.watermarkStyle,
                                opacity = options.watermarkOpacity
                            )
                        }

                        if (options.includePageNumbers && previewMode == PdfPreviewMode.CONTENT) {
                            val align = when (options.pageNumberPosition) {
                                PageNumberPosition.BOTTOM_LEFT -> Alignment.BottomStart
                                PageNumberPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                                PageNumberPosition.BOTTOM_CENTER -> Alignment.BottomCenter
                                PageNumberPosition.TOP_RIGHT -> Alignment.TopEnd
                            }
                            val numBottomPad = if (activeWm.isNotBlank() &&
                                options.watermarkStyle == WatermarkStyle.FOOTER_BANNER &&
                                options.pageNumberPosition != PageNumberPosition.TOP_RIGHT
                            ) 11.dp else 2.dp
                            Text(
                                text = options.formatPageNumber(safeSheetIndex, contentSheetCount),
                                color = PaperSheetInkMedium,
                                fontSize = 6.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(align)
                                    .padding(
                                        horizontal = 4.dp,
                                        vertical = if (options.pageNumberPosition == PageNumberPosition.TOP_RIGHT) 2.dp else numBottomPad
                                    )
                            )
                        }
                    }
                }

                // Live Summary Info + Mode Selector + Steppers
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Canlı PDF Önizleme",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val pageSummary = buildString {
                        if (options.includeCoverPage) append("Kapak + ")
                        if (options.includeTableOfContents) append("İçindekiler + ")
                        if (options.layoutMode == PdfPageLayoutMode.SINGLE) {
                            append("$totalPages sayfa")
                        } else {
                            append("$totalPages sayfa → $contentSheetCount yaprak")
                        }
                    }
                    Text(
                        text = "$pageSummary • Toplam $totalOutputSheets PDF syf.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val sizeLine = buildString {
                        append("Boyut: ")
                        append(DocumentImageProcessor.formatBytes(rawBytes))
                        append(" → ≈ ")
                        append(DocumentImageProcessor.formatBytes(estimatedBytes))
                        if (savingsPercent > 0 && !options.targetSizeEnabled) {
                            append(" (-%$savingsPercent)")
                        }
                    }
                    Text(
                        text = sizeLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )

                    if (previewMode == PdfPreviewMode.CONTENT && contentSheetCount > 1) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { previewSheetIndex = (safeSheetIndex - 1).coerceAtLeast(0) },
                                enabled = safeSheetIndex > 0,
                                modifier = Modifier.testTag("pdf_preview_prev_sheet")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Önceki sayfa önizlemesi"
                                )
                            }
                            Text(
                                text = if (options.layoutMode == PdfPageLayoutMode.SINGLE) {
                                    "Sayfa ${safeSheetIndex + 1}/$contentSheetCount"
                                } else {
                                    "Yaprak ${safeSheetIndex + 1}/$contentSheetCount"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { previewSheetIndex = (safeSheetIndex + 1).coerceAtMost(contentSheetCount - 1) },
                                enabled = safeSheetIndex < contentSheetCount - 1,
                                modifier = Modifier.testTag("pdf_preview_next_sheet")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Sonraki sayfa önizlemesi"
                                )
                            }
                        }
                    }

                    // Active Feature Badges
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (options.layoutMode != PdfPageLayoutMode.SINGLE) {
                            item { PreviewBadge(options.layoutMode.shortLabel) }
                        }
                        if (options.grayscaleOptimization) {
                            item { PreviewBadge("Gri Ton") }
                        }
                        if (options.includeCoverPage) {
                            item { PreviewBadge("Kapak") }
                        }
                        if (options.includeTableOfContents) {
                            item { PreviewBadge("İçindekiler") }
                        }
                        if (options.includePageNumbers) {
                            item { PreviewBadge("Sayfa No") }
                        }
                        if (activeWm.isNotBlank()) {
                            item { PreviewBadge("Filigran") }
                        }
                        if (options.includeSearchableTextLayer || hasOcrText) {
                            item { PreviewBadge(if (options.includeSearchableTextLayer) "Aranabilir OCR" else "OCR Hazır") }
                        }
                        if (options.passwordEnabled && options.pdfPassword.length >= 4) {
                            item { PreviewBadge("Şifreli") }
                        }
                    }
                }
            }

            // One-tap Live Cover / Watermark / TOC Preview Toggles
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = options.includeCoverPage,
                        onClick = {
                            val next = !options.includeCoverPage
                            onUpdateOptions(options.copy(includeCoverPage = next))
                            requestedPreviewMode = if (next) PdfPreviewMode.COVER else PdfPreviewMode.CONTENT
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Kapak") },
                        modifier = Modifier.testTag("pdf_preview_toggle_cover")
                    )
                }
                item {
                    FilterChip(
                        selected = options.watermarkEnabled,
                        onClick = {
                            val nextEnabled = !options.watermarkEnabled
                            val nextText = if (nextEnabled && options.watermarkText.isBlank()) {
                                "GİZLİ"
                            } else {
                                options.watermarkText
                            }
                            onUpdateOptions(
                                options.copy(
                                    watermarkEnabled = nextEnabled,
                                    watermarkText = nextText
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.BrandingWatermark,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Filigran") },
                        modifier = Modifier.testTag("pdf_preview_toggle_watermark")
                    )
                }
                item {
                    FilterChip(
                        selected = options.includeTableOfContents,
                        onClick = {
                            val next = !options.includeTableOfContents
                            onUpdateOptions(options.copy(includeTableOfContents = next))
                            requestedPreviewMode = if (next) PdfPreviewMode.TOC else PdfPreviewMode.CONTENT
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Toc,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("İçindekiler") },
                        modifier = Modifier.testTag("pdf_preview_toggle_toc")
                    )
                }
            }

            // Sheet switcher when Cover or TOC is enabled
            if (availableModes.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Önizle:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    availableModes.forEach { mode ->
                        val selected = mode == previewMode
                        Surface(
                            onClick = { requestedPreviewMode = mode },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = if (selected) 1.dp else 0.5.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("pdf_preview_mode_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCoverPreviewSheet(
    title: String,
    categoryLabel: String,
    totalPages: Int,
    options: PdfExportOptions
) {
    val dateLabel = remember {
        SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(OpticalTealLight, RoundedCornerShape(2.dp))
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = categoryLabel.uppercase(),
                fontSize = 4.5.sp,
                fontWeight = FontWeight.Bold,
                color = OpticalTealLight,
                maxLines = 1
            )
            Text(
                text = title.ifBlank { "Belge" },
                fontSize = 7.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PaperSheetInkDark,
                maxLines = 3,
                lineHeight = 8.sp,
                overflow = TextOverflow.Ellipsis
            )
            if (options.coverSubtitle.isNotBlank()) {
                Text(
                    text = options.coverSubtitle,
                    fontSize = 5.sp,
                    color = PaperSheetInkMedium,
                    maxLines = 2,
                    lineHeight = 6.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
            if (options.coverNotes.isNotBlank()) {
                Text(
                    text = options.coverNotes,
                    fontSize = 4.2.sp,
                    color = PaperSheetInkMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(OutlineLight)
            )
            if (options.coverAuthorOrOrg.isNotBlank()) {
                Text(
                    text = options.coverAuthorOrOrg,
                    fontSize = 4.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PaperSheetInkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$dateLabel • $totalPages sayfa",
                fontSize = 4.2.sp,
                color = PaperSheetInkMedium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniTocPreviewSheet(
    totalPages: Int,
    hasCover: Boolean,
    perSheet: Int
) {
    val startPdfPage = (if (hasCover) 1 else 0) + 2
    val visibleRows = totalPages.coerceIn(1, 6)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "İÇİNDEKİLER",
            fontSize = 5.8.sp,
            fontWeight = FontWeight.ExtraBold,
            color = OpticalTealLight,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(OpticalTealLight.copy(alpha = 0.5f))
        )
        repeat(visibleRows) { idx ->
            val targetSheet = startPdfPage + (idx / perSheet.coerceAtLeast(1))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sayfa ${idx + 1}",
                    fontSize = 4.8.sp,
                    color = PaperSheetInkDark,
                    maxLines = 1
                )
                Text(
                    text = "$targetSheet",
                    fontSize = 4.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = PaperSheetInkMedium,
                    maxLines = 1
                )
            }
        }
        if (totalPages > visibleRows) {
            Text(
                text = "+${totalPages - visibleRows} sayfa daha",
                fontSize = 4.sp,
                color = PaperSheetInkMedium
            )
        }
    }
}

@Composable
private fun MiniContentPreviewSheet(
    pagePaths: List<String>,
    pageOffset: Int,
    grayscaleFilter: ColorFilter?,
    activeWm: String,
    options: PdfExportOptions
) {
    val pagePadding = if (options.pageSize == PdfPageSize.FIT && options.layoutMode == PdfPageLayoutMode.SINGLE) 0.dp else 5.dp
    val topPad = if (options.includePageNumbers && options.pageNumberPosition == PageNumberPosition.TOP_RIGHT) 10.dp else pagePadding
    val bottomPad = if (options.includePageNumbers || (activeWm.isNotBlank() && options.watermarkStyle == WatermarkStyle.FOOTER_BANNER)) 11.dp else pagePadding

    when (options.layoutMode) {
        PdfPageLayoutMode.SINGLE -> {
            val activePath = pagePaths.getOrNull(pageOffset)
            if (activePath != null) {
                MiniCellImage(
                    imagePath = activePath,
                    grayscaleFilter = grayscaleFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = pagePadding, end = pagePadding, top = topPad, bottom = bottomPad)
                )
            }
        }
        PdfPageLayoutMode.TWO_UP -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = pagePadding, end = pagePadding, top = topPad, bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(2) { slot ->
                    val path = pagePaths.getOrNull(pageOffset + slot)
                    Surface(
                        color = CheckerTileLight,
                        border = BorderStroke(0.5.dp, OutlineLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        if (path != null) {
                            MiniCellImage(
                                imagePath = path,
                                grayscaleFilter = grayscaleFilter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(1.5.dp)
                            )
                        }
                    }
                }
            }
        }
        PdfPageLayoutMode.FOUR_UP -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = pagePadding, end = pagePadding, top = topPad, bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(2) { rowIdx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        repeat(2) { colIdx ->
                            val slot = rowIdx * 2 + colIdx
                            val path = pagePaths.getOrNull(pageOffset + slot)
                            Surface(
                                color = CheckerTileLight,
                                border = BorderStroke(0.5.dp, OutlineLight),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .weight(1f)
                            ) {
                                if (path != null) {
                                    MiniCellImage(
                                        imagePath = path,
                                        grayscaleFilter = grayscaleFilter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(1.dp)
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
private fun LiveWatermarkOverlay(
    text: String,
    style: WatermarkStyle,
    opacity: Float
) {
    val alpha = computeLiveWatermarkAlpha(opacity, style)
    when (style) {
        WatermarkStyle.DIAGONAL_SINGLE -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    color = OpticalTealLight.copy(alpha = alpha),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.rotate(-32f)
                )
            }
        }
        WatermarkStyle.DIAGONAL_TILED -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(-32f),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                repeat(3) {
                    Text(
                        text = text,
                        color = OpticalTealLight.copy(alpha = alpha),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        WatermarkStyle.FOOTER_BANNER -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PaperSheetInkDark.copy(alpha = alpha))
                        .padding(vertical = 1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        color = Color.White,
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniCellImage(
    imagePath: String,
    grayscaleFilter: ColorFilter?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val readablePath by produceState<String?>(initialValue = null, imagePath) {
        value = withContext(Dispatchers.IO) {
            VaultSecurityManager.resolveReadablePath(context, imagePath)
        }
    }
    if (readablePath != null) {
        AsyncImage(
            model = File(readablePath!!),
            contentDescription = "PDF sayfa önizleme",
            contentScale = ContentScale.Fit,
            colorFilter = grayscaleFilter,
            modifier = modifier
        )
    }
}

@Composable
private fun PreviewBadge(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
internal fun PdfQuickPresetsSection(
    options: PdfExportOptions,
    hasOcrText: Boolean,
    documentTitle: String,
    documentCategory: DocumentCategory,
    savedProfiles: List<SavedPdfExportProfile>,
    onUpdateOptions: (PdfExportOptions) -> Unit,
    onSaveCustomProfile: (String, PdfExportOptions) -> Unit,
    onDeleteCustomProfile: (String) -> Unit
) {
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Hızlı Paylaşım Profilleri",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(
                onClick = {
                    newProfileName = ""
                    showSaveProfileDialog = true
                },
                modifier = Modifier.testTag("pdf_save_custom_profile_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Profil Kaydet", style = MaterialTheme.typography.labelMedium)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(QuickSharePreset.entries) { preset ->
                val isSelected = options.compression == preset.compression &&
                    options.targetSizeEnabled == preset.targetSizeEnabled &&
                    (!preset.targetSizeEnabled || abs(options.targetMaxSizeMb - preset.targetMaxSizeMb) < 0.05f) &&
                    options.layoutMode == preset.layoutMode &&
                    options.includeCoverPage == preset.includeCoverPage &&
                    options.includeTableOfContents == preset.includeTableOfContents
                Surface(
                    onClick = { onUpdateOptions(options.applyQuickPreset(preset, hasOcrText)) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("pdf_quick_preset_${preset.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = preset.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        if (savedProfiles.isNotEmpty()) {
            Text(
                text = "Kayıtlı Profillerim",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(savedProfiles, key = { it.id }) { profile ->
                    Surface(
                        onClick = { onUpdateOptions(profile.toPdfExportOptions(options)) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("pdf_custom_profile_card_${profile.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "${profile.compression.label} • ${profile.layoutMode.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteCustomProfile(profile.id) },
                                modifier = Modifier.testTag("pdf_delete_custom_profile_${profile.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "${profile.name} profilini sil",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val previewFilename = remember(documentTitle, documentCategory, options.filenameTemplate) {
        "${formatPdfExportFilename(documentTitle, documentCategory, options.filenameTemplate)}.pdf"
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Dosya Adı Şablonu",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = previewFilename,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PdfFilenameTemplate.entries) { tpl ->
                FilterChip(
                    selected = options.filenameTemplate == tpl,
                    onClick = { onUpdateOptions(options.copy(filenameTemplate = tpl)) },
                    label = { Text(tpl.label) },
                    modifier = Modifier.testTag("pdf_filename_tpl_${tpl.key.lowercase()}")
                )
            }
        }
    }

    if (showSaveProfileDialog) {
        AlertDialog(
            onDismissRequest = { showSaveProfileDialog = false },
            title = { Text("Özel PDF Profili Kaydet") },
            text = {
                OutlinedTextField(
                    value = newProfileName,
                    onValueChange = { newProfileName = it },
                    label = { Text("Profil Adı") },
                    placeholder = { Text("Örn. Vergi Arşivi, Muhasebe") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_custom_profile_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newProfileName.trim()
                        if (clean.isNotEmpty()) {
                            onSaveCustomProfile(clean, options)
                            showSaveProfileDialog = false
                        }
                    },
                    enabled = newProfileName.isNotBlank()
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveProfileDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }
}
