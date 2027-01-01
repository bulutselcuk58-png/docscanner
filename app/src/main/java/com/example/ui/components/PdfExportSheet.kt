package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PageEntity
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.PdfExportOptions
import com.example.scanner.PdfExporter
import com.example.scanner.SavedPdfExportProfile
import kotlin.math.roundToInt

/**
 * Modular PDF export sheet orchestrating the live preview card (with Cover/Watermark/TOC toggles),
 * quick-share presets, filename templates, export option sections, and print/save/share actions.
 */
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
            PdfTopQualityBar(
                imagePaths = imagePaths,
                options = options,
                onUpdateOptions = ::update
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable Controls Area
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PdfMiniPreviewCard(
                    pagePaths = imagePaths,
                    totalPages = pages.size,
                    rawBytes = rawBytes,
                    estimatedBytes = estimatedBytes,
                    savingsPercent = savingsPercent,
                    options = options,
                    onUpdateOptions = ::update,
                    documentTitle = documentTitle,
                    documentCategory = documentCategory,
                    hasOcrText = hasOcrText
                )

                PdfQuickPresetsSection(
                    options = options,
                    hasOcrText = hasOcrText,
                    documentTitle = documentTitle,
                    documentCategory = documentCategory,
                    savedProfiles = savedProfiles,
                    onUpdateOptions = ::update,
                    onSaveCustomProfile = onSaveCustomProfile,
                    onDeleteCustomProfile = onDeleteCustomProfile
                )

                PdfCompressionAndLayoutSection(
                    imagePaths = imagePaths,
                    options = options,
                    onUpdateOptions = ::update
                )

                PdfPageNumbersSection(
                    totalPages = pages.size,
                    options = options,
                    onUpdateOptions = ::update
                )

                PdfWatermarkSection(
                    options = options,
                    onUpdateOptions = ::update,
                    onSaveWatermarkToDocument = onSaveWatermarkToDocument
                )

                PdfSearchableOcrSection(
                    hasOcrText = hasOcrText,
                    options = options,
                    onUpdateOptions = ::update,
                    onRunBatchOcr = onRunBatchOcr
                )

                PdfCoverAndTocSection(
                    options = options,
                    onUpdateOptions = ::update
                )

                PdfHeaderFooterBatesSection(
                    options = options,
                    onUpdateOptions = ::update
                )

                PdfPasswordSection(
                    options = options,
                    onUpdateOptions = ::update
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PdfExportBottomBar(
                options = options,
                estimatedBytes = estimatedBytes,
                passwordValid = passwordValid,
                onPrint = { onPrint(options) },
                onSave = { onSave(options) },
                onShare = { onShare(options) }
            )
        }
    }
}
