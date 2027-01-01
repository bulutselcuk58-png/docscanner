package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.scanner.PendingScanPage
import com.example.scanner.ScanFilter
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.StudioBackgroundDark
import java.io.File
import java.util.Locale
import kotlin.math.roundToLong

data class BatchBundleProgressState(
    val isBundling: Boolean = false,
    val processedPages: Int = 0,
    val totalPages: Int = 0
) {
    val progressFraction: Float
        get() = if (totalPages <= 0) 0f else (processedPages.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
}

fun formatBatchPageCountLabel(count: Int): String = when {
    count <= 0 -> "Henüz sayfa yok"
    count == 1 -> "1 sayfa"
    else -> "$count sayfa"
}

fun formatBatchBundleStatusHint(
    pageCount: Int,
    retakeTargetIndex: Int?
): String {
    if (retakeTargetIndex != null && retakeTargetIndex in 0 until pageCount) {
        return "Sayfa ${retakeTargetIndex + 1} yeniden çekiliyor"
    }
    return when {
        pageCount <= 0 -> "Toplu Tarama • Çektikçe tek PDF'e eklenir"
        pageCount == 1 -> "1 sayfa kuyrukta • Devam edin veya PDF paketleyin"
        else -> "$pageCount sayfa hazır • Tek PDF olarak paketleyebilirsiniz"
    }
}

fun canBundleBatchToPdf(
    pageCount: Int,
    isBundling: Boolean
): Boolean = pageCount > 0 && !isBundling

fun <T> reorderPendingPages(
    pages: List<T>,
    fromIndex: Int,
    toIndex: Int
): List<T> {
    if (fromIndex !in pages.indices || toIndex !in pages.indices || fromIndex == toIndex) {
        return pages
    }
    val mutable = pages.toMutableList()
    val moved = mutable.removeAt(fromIndex)
    mutable.add(toIndex, moved)
    return mutable
}

fun buildBatchBundleDefaultTitle(
    baseTitle: String,
    pageCount: Int
): String {
    val trimmed = baseTitle.trim()
    if (trimmed.isNotEmpty()) return trimmed
    return if (pageCount > 1) {
        "Toplu Tarama ($pageCount Sayfa)"
    } else {
        "Toplu Tarama"
    }
}

fun estimateBatchPdfSizeBytes(
    pageCount: Int,
    jpegQuality: Int = 85
): Long {
    if (pageCount <= 0) return 0L
    val clampedQuality = jpegQuality.coerceIn(40, 100)
    // Approximate compressed scanned-page size (A4 JPEG inside PDF wrapper)
    val qualityFactor = 0.45 + ((clampedQuality - 40) / 60.0) * 1.15
    val perPageBytes = (340_000.0 * qualityFactor).roundToLong()
    val pdfOverheadBytes = 14_000L
    return pdfOverheadBytes + pageCount.toLong() * perPageBytes
}

fun formatEstimatedPdfSizeLabel(bytes: Long): String {
    if (bytes <= 0L) return "~0 KB"
    return if (bytes >= 1_000_000L) {
        val mb = bytes / 1_048_576.0
        String.format(Locale.forLanguageTag("tr-TR"), "~%.1f MB", mb)
    } else {
        val kb = (bytes / 1024L).coerceAtLeast(1L)
        "~$kb KB"
    }
}

fun computeBatchFilterSummary(filters: List<ScanFilter>): String {
    if (filters.isEmpty()) return "Varsayılan"
    val distinct = filters.distinct()
    return if (distinct.size == 1) {
        distinct.first().label
    } else {
        "Karma filtre (${distinct.size})"
    }
}

@Composable
fun CameraBatchModeStatusBanner(
    pageCount: Int,
    retakeTargetIndex: Int?,
    estimatedSizeLabel: String?,
    onQuickBundleClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val accent = when {
        retakeTargetIndex != null && retakeTargetIndex in 0 until pageCount -> FavoriteGold
        pageCount > 0 -> ScannerLaserCyan
        else -> Color.White.copy(alpha = 0.85f)
    }
    val hintText = formatBatchBundleStatusHint(pageCount, retakeTargetIndex)

    Surface(
        color = StudioBackgroundDark.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .then(
                if (pageCount > 0 && onQuickBundleClick != null) {
                    Modifier.clickable(onClick = onQuickBundleClick)
                } else {
                    Modifier
                }
            )
            .testTag("camera_batch_mode_status_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (pageCount > 0) Icons.Rounded.PictureAsPdf else Icons.Rounded.Layers,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = if (pageCount > 0 && estimatedSizeLabel != null) {
                    "$hintText • $estimatedSizeLabel"
                } else {
                    hintText
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CameraBatchQuickBundleDialog(
    pendingPages: List<PendingScanPage>,
    defaultTitle: String,
    defaultAutoFix: Boolean,
    jpegQuality: Int,
    onShareSinglePdf: (title: String, autoFixPerspectiveAndShadows: Boolean) -> Unit,
    onCustomizePdfExport: (title: String, autoFixPerspectiveAndShadows: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val initialTitle = remember(defaultTitle, pendingPages.size) {
        buildBatchBundleDefaultTitle(defaultTitle, pendingPages.size)
    }
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var autoFix by remember(defaultAutoFix) { mutableStateOf(defaultAutoFix) }
    val estimatedSize = remember(pendingPages.size, jpegQuality) {
        formatEstimatedPdfSizeLabel(estimateBatchPdfSizeBytes(pendingPages.size, jpegQuality))
    }
    val filterSummary = remember(pendingPages) {
        computeBatchFilterSummary(pendingPages.map { it.filter })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("camera_batch_bundle_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.PictureAsPdf,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Tek PDF Olarak Paketle",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${formatBatchPageCountLabel(pendingPages.size)} • $filterSummary",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = estimatedSize,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (pendingPages.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("camera_batch_bundle_preview_strip")
                    ) {
                        itemsIndexed(
                            items = pendingPages,
                            key = { index, page -> "${page.id}_$index" }
                        ) { index, page ->
                            Box(modifier = Modifier.size(width = 50.dp, height = 66.dp)) {
                                AsyncImage(
                                    model = File(page.originalPath),
                                    contentDescription = "Sayfa ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.78f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(3.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("PDF Belge Adı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("camera_batch_bundle_title_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { autoFix = !autoFix }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("camera_batch_bundle_autofix_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Oto Perspektif ve Gölge",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Tüm sayfaları tek seferde düzleştirip temizle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = autoFix,
                        onCheckedChange = { autoFix = it }
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onShareSinglePdf(
                                buildBatchBundleDefaultTitle(title, pendingPages.size),
                                autoFix
                            )
                        },
                        enabled = pendingPages.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("camera_batch_bundle_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tek PDF Oluştur ve Paylaş",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            onCustomizePdfExport(
                                buildBatchBundleDefaultTitle(title, pendingPages.size),
                                autoFix
                            )
                        },
                        enabled = pendingPages.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("camera_batch_bundle_customize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Kaydet ve PDF Ayarlarını Aç",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("camera_batch_bundle_cancel_button")
            ) {
                Text("İptal")
            }
        }
    )
}

@Composable
fun CameraBatchBundlingOverlay(
    progress: BatchBundleProgressState,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = progress.isBundling,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(enabled = false) {}
                .testTag("camera_batch_bundling_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = ScannerHudSurface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = ScannerLaserCyan,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = "Tek PDF hazırlanıyor...",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    if (progress.totalPages > 0) {
                        Text(
                            text = "Sayfa ${progress.processedPages.coerceAtLeast(1)} / ${progress.totalPages} işleniyor",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        LinearProgressIndicator(
                            progress = { progress.progressFraction },
                            color = ScannerLaserCyan,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}
