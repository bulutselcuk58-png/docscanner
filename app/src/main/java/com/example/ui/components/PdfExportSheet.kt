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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Toc
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.PageEntity
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.PageNumberFormat
import com.example.scanner.PageNumberPosition
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfExportOptions
import com.example.scanner.PdfExporter
import com.example.scanner.PdfFilenameTemplate
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.PdfPageSize
import com.example.ui.theme.CheckerTileLight
import com.example.ui.theme.OpticalTealLight
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.PaperSheetInkDark
import com.example.ui.theme.PaperSheetInkMedium
import com.example.scanner.QuickSharePreset
import com.example.scanner.SavedPdfExportProfile
import com.example.scanner.WatermarkStyle
import com.example.scanner.formatPdfExportFilename
import com.example.security.VaultSecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.ceil
import kotlin.math.roundToInt

private val WatermarkPresets = listOf("KOPYA", "GİZLİ", "TASLAK", "ONAYLANDI", "İÇ KULLANIM")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfExportSheet(
    pages: List<PageEntity>,
    initialOptions: PdfExportOptions,
    onOptionsChange: (PdfExportOptions) -> Unit,
    onSaveWatermarkToDocument: (String) -> Unit,
    onPrint: (PdfExportOptions) -> Unit,
    onSave: (PdfExportOptions) -> Unit,
    onShare: (PdfExportOptions) -> Unit,
    onDismiss: () -> Unit,
    hasOcrText: Boolean = false,
    onRunBatchOcr: (() -> Unit)? = null,
    documentTitle: String = "Belge",
    documentCategory: DocumentCategory = DocumentCategory.OTHER,
    savedProfiles: List<SavedPdfExportProfile> = emptyList(),
    onSaveCustomProfile: (String, PdfExportOptions) -> Unit = { _, _ -> },
    onDeleteCustomProfile: (String) -> Unit = {}
) {
    var options by remember { mutableStateOf(initialOptions) }
    var passwordVisible by remember { mutableStateOf(false) }
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var newProfileName by remember { mutableStateOf("") }
    val passwordValid = !options.passwordEnabled || options.pdfPassword.length >= 4
    val imagePaths = remember(pages) { pages.map { it.processedPath } }
    val rawBytes = remember(imagePaths) { PdfExporter.rawTotalSizeBytes(imagePaths) }
    val estimatedBytes = remember(imagePaths, options) {
        PdfExporter.estimatePdfSizeBytes(imagePaths, options)
    }
    val savingsPercent = remember(rawBytes, estimatedBytes) {
        if (rawBytes > 0L && estimatedBytes < rawBytes) {
            (((rawBytes - estimatedBytes).toDouble() / rawBytes.toDouble()) * 100.0).roundToInt().coerceIn(1, 95)
        } else 0
    }

    fun update(next: PdfExportOptions) {
        options = next
        onOptionsChange(next)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Fixed Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("PDF Dışa Aktar", style = MaterialTheme.typography.titleLarge)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (options.targetSizeEnabled) {
                                "Hedef ≤ %.1f MB".format(options.targetMaxSizeMb)
                            } else {
                                "≈ ${DocumentImageProcessor.formatBytes(estimatedBytes)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (savingsPercent > 0 && !options.targetSizeEnabled) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "≈ %$savingsPercent daha küçük",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (options.targetSizeEnabled) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Akıllı boyut sınırı aktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            // Always-visible quick size & quality selector before sharing/saving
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
                            update(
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
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable Controls Area
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Mini Preview Card
                PdfMiniPreviewCard(
                    pagePaths = imagePaths,
                    totalPages = pages.size,
                    rawBytes = rawBytes,
                    estimatedBytes = estimatedBytes,
                    savingsPercent = savingsPercent,
                    options = options,
                    hasOcrText = hasOcrText
                )

                // Quick Share Presets (1-tap configuration)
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
                                (!preset.targetSizeEnabled || kotlin.math.abs(options.targetMaxSizeMb - preset.targetMaxSizeMb) < 0.05f) &&
                                options.layoutMode == preset.layoutMode
                            Surface(
                                onClick = {
                                    update(options.applyQuickPreset(preset, hasOcrText))
                                },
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
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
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
                                    onClick = { update(profile.toPdfExportOptions(options)) },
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

                // Filename Template Picker & Live Preview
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
                                onClick = { update(options.copy(filenameTemplate = tpl)) },
                                label = { Text(tpl.label) },
                                modifier = Modifier.testTag("pdf_filename_tpl_${tpl.key.lowercase()}")
                            )
                        }
                    }
                }

                // SECTION 1: Dosya Boyutu Optimizasyonu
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
                                    update(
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
                                            update(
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

                        // Fine-grained quality slider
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
                                    update(options.copy(customQualityPercent = value.roundToInt().coerceIn(40, 95)))
                                },
                                valueRange = 40f..95f,
                                modifier = Modifier.testTag("pdf_quality_slider")
                            )
                        }

                        // Grayscale size optimization switch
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
                                onCheckedChange = { update(options.copy(grayscaleOptimization = it)) },
                                modifier = Modifier.testTag("pdf_grayscale_switch")
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        // Target Max File Size (MB) Smart Compression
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
                                onCheckedChange = { update(options.copy(targetSizeEnabled = it)) },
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
                                            selected = kotlin.math.abs(options.targetMaxSizeMb - presetMb) < 0.05f,
                                            onClick = { update(options.copy(targetMaxSizeMb = presetMb)) },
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
                                        update(options.copy(targetMaxSizeMb = snapped))
                                    },
                                    valueRange = 0.5f..10.0f,
                                    steps = 18,
                                    modifier = Modifier.testTag("pdf_target_size_slider")
                                )
                            }
                        }

                        // Page Size Chips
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
                                    onClick = { update(options.copy(pageSize = size)) },
                                    label = { Text(shortLabel) },
                                    modifier = Modifier.testTag("pdf_pagesize_${size.name.lowercase()}")
                                )
                            }
                        }

                        // Multi-up Page Layout Chips (1, 2-up, 4-up)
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
                                        update(options.copy(layoutMode = mode, pageSize = nextSize))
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

                // SECTION 2: Sayfa Numarası Ekleme
                ExportSectionCard(
                    icon = Icons.Rounded.FormatListNumbered,
                    title = "Sayfa Numarası",
                    trailing = {
                        Switch(
                            checked = options.includePageNumbers,
                            onCheckedChange = { update(options.copy(includePageNumbers = it)) },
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
                                        onClick = { update(options.copy(pageNumberFormat = fmt)) },
                                        label = {
                                            val preview = when (fmt) {
                                                PageNumberFormat.SLASH -> "1 / ${pages.size.coerceAtLeast(1)}"
                                                PageNumberFormat.LABELED -> "Sayfa 1 / ${pages.size.coerceAtLeast(1)}"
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
                                        onClick = { update(options.copy(pageNumberPosition = pos)) },
                                        label = { Text(pos.label) },
                                        modifier = Modifier.testTag("pdf_pagenum_pos_${pos.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // SECTION 3: Filigran Koyma
                ExportSectionCard(
                    icon = Icons.AutoMirrored.Rounded.BrandingWatermark,
                    title = "Filigran",
                    trailing = {
                        Switch(
                            checked = options.watermarkEnabled,
                            onCheckedChange = { enabled ->
                                val defaultText = if (enabled && options.watermarkText.isBlank()) "GİZLİ" else options.watermarkText
                                update(options.copy(watermarkEnabled = enabled, watermarkText = defaultText))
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
                                onValueChange = { update(options.copy(watermarkText = it)) },
                                label = { Text("Filigran Metni") },
                                placeholder = { Text("Örn. GİZLİ, KOPYA, TASLAK") },
                                singleLine = true,
                                trailingIcon = {
                                    if (options.watermarkText.isNotEmpty()) {
                                        IconButton(onClick = { update(options.copy(watermarkText = "")) }) {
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
                                        onClick = { update(options.copy(watermarkText = preset)) },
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
                                        onClick = { update(options.copy(watermarkStyle = style)) },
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
                                        update(options.copy(watermarkOpacity = value.coerceIn(0.08f, 0.5f)))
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

                // SECTION 4: Aranabilir PDF (OCR Metin Katmanı)
                ExportSectionCard(
                    icon = Icons.Rounded.Search,
                    title = "Aranabilir PDF (Metni Seçilebilir)",
                    trailing = {
                        Switch(
                            checked = options.includeSearchableTextLayer,
                            onCheckedChange = { enabled ->
                                update(options.copy(includeSearchableTextLayer = enabled))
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

                // SECTION 4B: Kapak Sayfası & İçindekiler Özeti
                ExportSectionCard(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "Kapak Sayfası & İçindekiler",
                    trailing = {
                        Switch(
                            checked = options.includeCoverPage,
                            onCheckedChange = { enabled ->
                                update(options.copy(includeCoverPage = enabled))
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
                                    onValueChange = { update(options.copy(coverSubtitle = it)) },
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
                                    onValueChange = { update(options.copy(coverAuthorOrOrg = it)) },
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
                                    onValueChange = { update(options.copy(coverNotes = it)) },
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
                                    update(options.copy(includeTableOfContents = enabled))
                                },
                                modifier = Modifier.testTag("pdf_toc_switch")
                            )
                        }
                    }
                }

                // SECTION 4C: Üstbilgi, Altbilgi & Bates Numaralandırma
                ExportSectionCard(
                    icon = Icons.Rounded.ConfirmationNumber,
                    title = "Üstbilgi, Altbilgi & Bates No"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = options.headerText,
                            onValueChange = { update(options.copy(headerText = it)) },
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
                            onValueChange = { update(options.copy(footerText = it)) },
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
                                    update(options.copy(batesEnabled = enabled))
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
                                        onValueChange = { update(options.copy(batesPrefix = it.take(12))) },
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
                                            update(options.copy(batesStartNumber = parsed))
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
                                            onClick = { update(options.copy(batesDigits = d)) },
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

                // SECTION 5: Parola Koruması (Şifreli PDF)
                ExportSectionCard(
                    icon = Icons.Rounded.Lock,
                    title = "Parola Koruması (Şifreli PDF)",
                    trailing = {
                        Switch(
                            checked = options.passwordEnabled,
                            onCheckedChange = { enabled ->
                                update(options.copy(passwordEnabled = enabled))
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
                                onValueChange = { update(options.copy(pdfPassword = it)) },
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
                                        update(options.copy(allowPdfPrinting = allow))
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

            // Fixed Bottom Action Bar
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onPrint(options) },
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
                    onClick = { onSave(options) },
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
                    onClick = { onShare(options) },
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
    }
}

@Composable
private fun ExportSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
private fun PdfMiniPreviewCard(
    pagePaths: List<String>,
    totalPages: Int,
    rawBytes: Long,
    estimatedBytes: Long,
    savingsPercent: Int,
    options: PdfExportOptions,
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
    val sheetCount = ceil(totalPages.coerceAtLeast(1) / perSheet.toDouble())
        .toInt()
        .coerceAtLeast(1)
    var previewSheetIndex by remember(pagePaths.size, options.layoutMode) { mutableIntStateOf(0) }
    val safeSheetIndex = previewSheetIndex.coerceIn(0, sheetCount - 1)
    val pageOffset = safeSheetIndex * perSheet

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live miniature PDF page sheet
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                border = BorderStroke(0.8.dp, OutlineLight),
                modifier = Modifier
                    .width(78.dp)
                    .aspectRatio(ratio)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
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

                    // Live Watermark Overlay
                    if (activeWm.isNotBlank()) {
                        when (options.watermarkStyle) {
                            WatermarkStyle.DIAGONAL_SINGLE -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = activeWm,
                                        color = OpticalTealLight.copy(alpha = options.watermarkOpacity.coerceIn(0.1f, 0.7f)),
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
                                            text = activeWm,
                                            color = OpticalTealLight.copy(alpha = options.watermarkOpacity.coerceIn(0.1f, 0.7f)),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            WatermarkStyle.FOOTER_BANNER -> {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(PaperSheetInkDark.copy(alpha = (options.watermarkOpacity * 1.3f).coerceIn(0.18f, 0.72f)))
                                        .padding(vertical = 1.5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = activeWm,
                                        color = Color.White,
                                        fontSize = 6.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Live Page Number Overlay
                    if (options.includePageNumbers) {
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
                            text = options.formatPageNumber(safeSheetIndex, sheetCount),
                            color = PaperSheetInkMedium,
                            fontSize = 6.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .align(align)
                                .padding(horizontal = 4.dp, vertical = if (options.pageNumberPosition == PageNumberPosition.TOP_RIGHT) 2.dp else numBottomPad)
                        )
                    }
                }
            }

            // Live Summary Info + Multi-page Preview Steppers
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Canlı PDF Önizleme",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val pageSummary = if (options.layoutMode == PdfPageLayoutMode.SINGLE) {
                    "$totalPages sayfa"
                } else {
                    "$totalPages sayfa → $sheetCount yaprak (${options.layoutMode.shortLabel})"
                }
                Text(
                    text = "$pageSummary • ${options.pageSize.label.substringBefore(" ")} • %${options.customQualityPercent}",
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
                if (sheetCount > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                "Sayfa ${safeSheetIndex + 1}/$sheetCount"
                            } else {
                                "Yaprak ${safeSheetIndex + 1}/$sheetCount"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = { previewSheetIndex = (safeSheetIndex + 1).coerceAtMost(sheetCount - 1) },
                            enabled = safeSheetIndex < sheetCount - 1,
                            modifier = Modifier.testTag("pdf_preview_next_sheet")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Sonraki sayfa önizlemesi"
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    if (options.layoutMode != PdfPageLayoutMode.SINGLE) {
                        PreviewBadge(options.layoutMode.shortLabel)
                    }
                    if (options.grayscaleOptimization) {
                        PreviewBadge("Gri Ton")
                    }
                    if (options.includePageNumbers) {
                        PreviewBadge("Sayfa No")
                    }
                    if (activeWm.isNotBlank()) {
                        PreviewBadge("Filigran")
                    }
                    if (options.includeSearchableTextLayer) {
                        PreviewBadge("Aranabilir OCR")
                    }
                    if (options.passwordEnabled && options.pdfPassword.length >= 4) {
                        PreviewBadge("Şifreli")
                    }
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
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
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
