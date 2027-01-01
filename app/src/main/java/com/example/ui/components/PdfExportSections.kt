package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Toc
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.PageNumberFormat
import com.example.scanner.PageNumberPosition
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfExportOptions
import com.example.scanner.PdfExporter
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.PdfPageSize
import com.example.scanner.WatermarkStyle
import kotlin.math.abs
import kotlin.math.roundToInt

private val WatermarkPresets = listOf("KOPYA", "GİZLİ", "TASLAK", "ONAYLANDI", "İÇ KULLANIM")

@Composable
internal fun ExportSectionCard(
    icon: ImageVector,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

@Composable
internal fun PdfCompressionAndLayoutSection(
    imagePaths: List<String>,
    options: PdfExportOptions,
    onUpdateOptions: (PdfExportOptions) -> Unit
) {
    ExportSectionCard(
        icon = Icons.Rounded.Compress,
        title = "Dosya Boyutu Optimizasyonu"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PdfCompressionPreset.entries.forEach { preset ->
                val selected = preset == options.compression
                val presetEstimate = remember(imagePaths, preset, options.grayscaleOptimization, options.layoutMode) {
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
                                customQualityPercent = preset.jpegQuality
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_preset_${preset.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = {
                                onUpdateOptions(
                                    options.copy(
                                        compression = preset,
                                        customQualityPercent = preset.jpegQuality
                                    )
                                )
                            }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = preset.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = DocumentImageProcessor.formatBytes(presetEstimate),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(top = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sıkıştırma Kalitesi",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "%${options.customQualityPercent}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = options.customQualityPercent.toFloat(),
                    onValueChange = { value ->
                        onUpdateOptions(options.copy(customQualityPercent = value.roundToInt().coerceIn(40, 95)))
                    },
                    valueRange = 40f..95f,
                    modifier = Modifier.testTag("pdf_quality_slider")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gri Tonlamalı Optimize Et", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Renk bilgisini azaltarak metin belgelerini küçültür",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = options.grayscaleOptimization,
                    onCheckedChange = { onUpdateOptions(options.copy(grayscaleOptimization = it)) },
                    modifier = Modifier.testTag("pdf_grayscale_switch")
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hedef Boyut Sınırı (MB)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Kurum / e-posta limiti için kalite ve çözünürlüğü otomatik ayarlar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = options.targetSizeEnabled,
                    onCheckedChange = { onUpdateOptions(options.copy(targetSizeEnabled = it)) },
                    modifier = Modifier.testTag("pdf_target_size_switch")
                )
            }

            AnimatedVisibility(
                visible = options.targetSizeEnabled,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0.5f, 1.0f, 2.0f, 5.0f)) { presetMb ->
                            val label = if (presetMb < 1f) "500 KB" else "${presetMb.toInt()} MB"
                            FilterChip(
                                selected = abs(options.targetMaxSizeMb - presetMb) < 0.05f,
                                onClick = { onUpdateOptions(options.copy(targetMaxSizeMb = presetMb)) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("pdf_target_preset_${label.replace(" ", "_").lowercase()}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Maksimum Hedef",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "%.1f MB".format(options.targetMaxSizeMb),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = options.targetMaxSizeMb.coerceIn(0.5f, 10.0f),
                        onValueChange = { v ->
                            val snapped = ((v * 2f).roundToInt() / 2f).coerceIn(0.5f, 10.0f)
                            onUpdateOptions(options.copy(targetMaxSizeMb = snapped))
                        },
                        valueRange = 0.5f..10.0f,
                        steps = 18,
                        modifier = Modifier.testTag("pdf_target_size_slider")
                    )
                }
            }

            Text(
                text = "Sayfa Boyutu",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(PdfPageSize.entries) { size ->
                    val shortLabel = when (size) {
                        PdfPageSize.A4 -> "A4"
                        PdfPageSize.LETTER -> "Letter"
                        PdfPageSize.FIT -> "Görsel Boyutu"
                    }
                    val isFitBlocked = size == PdfPageSize.FIT && options.layoutMode != PdfPageLayoutMode.SINGLE
                    FilterChip(
                        selected = options.pageSize == size,
                        enabled = !isFitBlocked,
                        onClick = { onUpdateOptions(options.copy(pageSize = size)) },
                        label = { Text(shortLabel) },
                        modifier = Modifier.testTag("pdf_pagesize_${size.name.lowercase()}")
                    )
                }
            }

            Text(
                text = "Sayfa Yerleşimi (Çoklu PDF)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(PdfPageLayoutMode.entries) { mode ->
                    FilterChip(
                        selected = options.layoutMode == mode,
                        onClick = {
                            val nextSize = if (mode != PdfPageLayoutMode.SINGLE && options.pageSize == PdfPageSize.FIT) {
                                PdfPageSize.A4
                            } else {
                                options.pageSize
                            }
                            onUpdateOptions(options.copy(layoutMode = mode, pageSize = nextSize))
                        },
                        leadingIcon = if (mode != PdfPageLayoutMode.SINGLE) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text(mode.shortLabel) },
                        modifier = Modifier.testTag("pdf_layout_${mode.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
internal fun PdfPageNumbersSection(
    totalPages: Int,
    options: PdfExportOptions,
    onUpdateOptions: (PdfExportOptions) -> Unit
) {
    ExportSectionCard(
        icon = Icons.Rounded.FormatListNumbered,
        title = "Sayfa Numarası",
        trailing = {
            Switch(
                checked = options.includePageNumbers,
                onCheckedChange = { onUpdateOptions(options.copy(includePageNumbers = it)) },
                modifier = Modifier.testTag("pdf_page_numbers_switch")
            )
        }
    ) {
        AnimatedVisibility(
            visible = options.includePageNumbers,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Biçim",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PageNumberFormat.entries) { fmt ->
                        FilterChip(
                            selected = options.pageNumberFormat == fmt,
                            onClick = { onUpdateOptions(options.copy(pageNumberFormat = fmt)) },
                            label = {
                                val preview = when (fmt) {
                                    PageNumberFormat.SLASH -> "1 / ${totalPages.coerceAtLeast(1)}"
                                    PageNumberFormat.LABELED -> "Sayfa 1 / ${totalPages.coerceAtLeast(1)}"
                                    PageNumberFormat.SIMPLE -> "1"
                                }
                                Text(preview)
                            },
                            modifier = Modifier.testTag("pdf_pagenum_fmt_${fmt.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = "Konum",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PageNumberPosition.entries) { pos ->
                        FilterChip(
                            selected = options.pageNumberPosition == pos,
                            onClick = { onUpdateOptions(options.copy(pageNumberPosition = pos)) },
                            label = { Text(pos.label) },
                            modifier = Modifier.testTag("pdf_pagenum_pos_${pos.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfWatermarkSection(
    options: PdfExportOptions,
    onUpdateOptions: (PdfExportOptions) -> Unit,
    onSaveWatermarkToDocument: (String) -> Unit
) {
    ExportSectionCard(
        icon = Icons.AutoMirrored.Rounded.BrandingWatermark,
        title = "Filigran",
        trailing = {
            Switch(
                checked = options.watermarkEnabled,
                onCheckedChange = { enabled ->
                    val defaultText = if (enabled && options.watermarkText.isBlank()) "GİZLİ" else options.watermarkText
                    onUpdateOptions(options.copy(watermarkEnabled = enabled, watermarkText = defaultText))
                },
                modifier = Modifier.testTag("pdf_watermark_switch")
            )
        }
    ) {
        AnimatedVisibility(
            visible = options.watermarkEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = options.watermarkText,
                    onValueChange = { onUpdateOptions(options.copy(watermarkText = it)) },
                    label = { Text("Filigran Metni") },
                    placeholder = { Text("Örn. GİZLİ, KOPYA, TASLAK") },
                    singleLine = true,
                    trailingIcon = {
                        if (options.watermarkText.isNotEmpty()) {
                            IconButton(onClick = { onUpdateOptions(options.copy(watermarkText = "")) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Metni temizle")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_watermark_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WatermarkPresets) { preset ->
                        FilterChip(
                            selected = options.watermarkText.equals(preset, ignoreCase = true),
                            onClick = { onUpdateOptions(options.copy(watermarkText = preset)) },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "Yerleşim Düzeni",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WatermarkStyle.entries) { style ->
                        FilterChip(
                            selected = options.watermarkStyle == style,
                            onClick = { onUpdateOptions(options.copy(watermarkStyle = style)) },
                            label = { Text(style.label) },
                            modifier = Modifier.testTag("pdf_wm_style_${style.name.lowercase()}")
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Görünürlük / Yoğunluk",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "%${(options.watermarkOpacity * 100).roundToInt()}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = options.watermarkOpacity,
                        onValueChange = { value ->
                            onUpdateOptions(options.copy(watermarkOpacity = value.coerceIn(0.08f, 0.5f)))
                        },
                        valueRange = 0.08f..0.5f,
                        modifier = Modifier.testTag("pdf_watermark_opacity_slider")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            onSaveWatermarkToDocument(
                                if (options.watermarkEnabled) options.watermarkText.trim() else ""
                            )
                        },
                        modifier = Modifier.testTag("pdf_watermark_save_to_doc")
                    ) {
                        Text("Belgeye varsayılan kaydet")
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfSearchableOcrSection(
    hasOcrText: Boolean,
    options: PdfExportOptions,
    onUpdateOptions: (PdfExportOptions) -> Unit,
    onRunBatchOcr: (() -> Unit)?
) {
    ExportSectionCard(
        icon = Icons.Rounded.Search,
        title = "Aranabilir PDF (Metni Seçilebilir)",
        trailing = {
            Switch(
                checked = options.includeSearchableTextLayer,
                onCheckedChange = { enabled ->
                    onUpdateOptions(options.copy(includeSearchableTextLayer = enabled))
                },
                modifier = Modifier.testTag("pdf_searchable_ocr_switch")
            )
        }
    ) {
        if (hasOcrText) {
            Text(
                text = "Metin satırları PDF sayfalarının üzerine görünmez, seçilebilir ve aranabilir Unicode katman olarak gömülür.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "Bu belgede henüz kayıtlı OCR yok. Anahtar açıksa dışa aktarma sırasında her sayfa otomatik taranıp metin seçilebilir PDF oluşturulur.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onRunBatchOcr != null) {
                TextButton(
                    onClick = onRunBatchOcr,
                    modifier = Modifier.testTag("pdf_run_batch_ocr_button")
                ) {
                    Text("Önceden OCR Metnini İncele")
                }
            }
        }
    }
}

@Composable
internal fun PdfCoverAndTocSection(
    options: PdfExportOptions,
    onUpdateOptions: (PdfExportOptions) -> Unit
) {
    ExportSectionCard(
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        title = "Kapak Sayfası & İçindekiler",
        trailing = {
            Switch(
                checked = options.includeCoverPage,
                onCheckedChange = { enabled ->
                    onUpdateOptions(options.copy(includeCoverPage = enabled))
                },
                modifier = Modifier.testTag("pdf_cover_page_switch")
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "PDF başına profesyonel kapak sayfası ekleyerek başlık, tarih, kurum ve özet not bilgisini gösterin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(
                visible = options.includeCoverPage,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = options.coverSubtitle,
                        onValueChange = { onUpdateOptions(options.copy(coverSubtitle = it)) },
                        label = { Text("Alt Başlık (isteğe bağlı)") },
                        placeholder = { Text("Örn: 2026 Yılı Sözleşme Dosyası") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_cover_subtitle_input")
                    )
                    OutlinedTextField(
                        value = options.coverAuthorOrOrg,
                        onValueChange = { onUpdateOptions(options.copy(coverAuthorOrOrg = it)) },
                        label = { Text("Hazırlayan / Kurum (isteğe bağlı)") },
                        placeholder = { Text("Örn: Finans Departmanı") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_cover_author_input")
                    )
                    OutlinedTextField(
                        value = options.coverNotes,
                        onValueChange = { onUpdateOptions(options.copy(coverNotes = it)) },
                        label = { Text("Kapak Özet Notu (isteğe bağlı)") },
                        placeholder = { Text("Dosya içeriği hakkında kısa açıklama") },
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_cover_notes_input")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Toc,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "İçindekiler Özeti Sayfası",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Her sayfanın PDF numarasını gösteren özet tablo ekler",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = options.includeTableOfContents,
                    onCheckedChange = { enabled ->
                        onUpdateOptions(options.copy(includeTableOfContents = enabled))
                    },
                    modifier = Modifier.testTag("pdf_toc_switch")
                )
            }
        }
    }
}

@Composable
internal fun PdfHeaderFooterBatesSection(
    options: PdfExportOptions,
    onUpdateOptions: (PdfExportOptions) -> Unit
) {
    ExportSectionCard(
        icon = Icons.Rounded.ConfirmationNumber,
        title = "Üstbilgi, Altbilgi & Bates No"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = options.headerText,
                onValueChange = { onUpdateOptions(options.copy(headerText = it)) },
                label = { Text("Üstbilgi (isteğe bağlı)") },
                placeholder = { Text("Örn: Hukuk Dosyası • Gizli") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_header_text_input")
            )
            OutlinedTextField(
                value = options.footerText,
                onValueChange = { onUpdateOptions(options.copy(footerText = it)) },
                label = { Text("Altbilgi (isteğe bağlı)") },
                placeholder = { Text("Örn: © 2025 Belge Arşivi") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_footer_text_input")
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bates Numaralandırma",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Her sayfaya sıralı hukuki/arşiv referans kodu basar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = options.batesEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateOptions(options.copy(batesEnabled = enabled))
                    },
                    modifier = Modifier.testTag("pdf_bates_switch")
                )
            }

            AnimatedVisibility(
                visible = options.batesEnabled,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = options.batesPrefix,
                            onValueChange = { onUpdateOptions(options.copy(batesPrefix = it.take(12))) },
                            label = { Text("Ön Ek") },
                            placeholder = { Text("BELGE-") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("pdf_bates_prefix_input")
                        )
                        OutlinedTextField(
                            value = options.batesStartNumber.toString(),
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(7)
                                val parsed = digits.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                onUpdateOptions(options.copy(batesStartNumber = parsed))
                            },
                            label = { Text("Başlangıç") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_bates_start_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Basamak:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(4, 5, 6).forEach { d ->
                            FilterChip(
                                selected = options.batesDigits == d,
                                onClick = { onUpdateOptions(options.copy(batesDigits = d)) },
                                label = { Text("$d") },
                                modifier = Modifier.testTag("pdf_bates_digits_$d")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = options.formatBatesNumber(0),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfPasswordSection(
    options: PdfExportOptions,
    onUpdateOptions: (PdfExportOptions) -> Unit
) {
    var passwordVisible by remember { mutableStateOf(false) }

    ExportSectionCard(
        icon = Icons.Rounded.Lock,
        title = "Parola Koruması (Şifreli PDF)",
        trailing = {
            Switch(
                checked = options.passwordEnabled,
                onCheckedChange = { enabled ->
                    onUpdateOptions(options.copy(passwordEnabled = enabled))
                },
                modifier = Modifier.testTag("pdf_password_switch")
            )
        }
    ) {
        AnimatedVisibility(
            visible = options.passwordEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val isTooShort = options.pdfPassword.length < 4
                OutlinedTextField(
                    value = options.pdfPassword,
                    onValueChange = { onUpdateOptions(options.copy(pdfPassword = it)) },
                    label = { Text("PDF Açılış Parolası") },
                    placeholder = { Text("En az 4 karakter") },
                    singleLine = true,
                    isError = isTooShort,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    supportingText = {
                        if (isTooShort) {
                            Text("En az 4 karakterli parola girin")
                        } else {
                            Text("128-bit standart PDF şifrelemesi uygulanır")
                        }
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("pdf_password_visibility_toggle")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (passwordVisible) "Parolayı gizle" else "Parolayı göster"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_password_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Yazdırmaya izin ver",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Kapalıysa PDF okuyucularda yazdırma kısıtlanır",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = options.allowPdfPrinting,
                        onCheckedChange = { allow ->
                            onUpdateOptions(options.copy(allowPdfPrinting = allow))
                        },
                        modifier = Modifier.testTag("pdf_allow_printing_switch")
                    )
                }
            }
        }
        if (!options.passwordEnabled) {
            Text(
                text = "PDF dosyasını paylaşırken veya kaydederken parola ile koruyun.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun PdfExportBottomBar(
    options: PdfExportOptions,
    estimatedBytes: Long,
    passwordValid: Boolean,
    onPrint: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onPrint,
            enabled = passwordValid,
            shape = RoundedCornerShape(12.dp),
            color = if (passwordValid) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
            },
            modifier = Modifier
                .height(50.dp)
                .width(56.dp)
                .testTag("pdf_export_print_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Print,
                    contentDescription = "Yazdır",
                    tint = if (passwordValid) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    }
                )
            }
        }

        Surface(
            onClick = onSave,
            enabled = passwordValid,
            shape = RoundedCornerShape(12.dp),
            color = if (passwordValid) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            },
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag("pdf_export_save_button")
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = if (passwordValid) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f)
                    },
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Kaydet",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (passwordValid) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f)
                    }
                )
            }
        }

        Button(
            onClick = onShare,
            enabled = passwordValid,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag("pdf_export_share_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (options.targetSizeEnabled) {
                    "Paylaş (≤%.1f MB)".format(options.targetMaxSizeMb)
                } else {
                    "Paylaş (${DocumentImageProcessor.formatBytes(estimatedBytes)})"
                },
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}
