package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.scanner.PendingScanPage
import com.example.ui.theme.ErrorDark
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerLaserCyan
import java.io.File

/**
 * Pure helper to reorder [pages] by moving [fromIndex] to [toIndex]
 * while keeping the currently active page index pointing to the same page.
 */
fun movePendingPage(
    pages: List<PendingScanPage>,
    activeIndex: Int,
    fromIndex: Int,
    toIndex: Int
): Pair<List<PendingScanPage>, Int> {
    if (fromIndex !in pages.indices || toIndex !in pages.indices || fromIndex == toIndex) {
        return pages to activeIndex
    }
    val mutable = pages.toMutableList()
    val moved = mutable.removeAt(fromIndex)
    mutable.add(toIndex, moved)

    val nextActive = when {
        activeIndex == fromIndex -> toIndex
        fromIndex < activeIndex && toIndex >= activeIndex -> activeIndex - 1
        fromIndex > activeIndex && toIndex <= activeIndex -> activeIndex + 1
        else -> activeIndex
    }.coerceIn(0, mutable.lastIndex)

    return mutable to nextActive
}

/**
 * Pure helper to remove the page at [removeIndex] and return the updated list
 * paired with a safely clamped active index.
 */
fun removePendingPage(
    pages: List<PendingScanPage>,
    activeIndex: Int,
    removeIndex: Int
): Pair<List<PendingScanPage>, Int> {
    if (removeIndex !in pages.indices) return pages to activeIndex
    val mutable = pages.toMutableList()
    mutable.removeAt(removeIndex)
    if (mutable.isEmpty()) return emptyList<PendingScanPage>() to 0

    val nextActive = when {
        removeIndex < activeIndex -> activeIndex - 1
        removeIndex == activeIndex -> activeIndex.coerceAtMost(mutable.lastIndex)
        else -> activeIndex
    }.coerceIn(0, mutable.lastIndex)

    return mutable to nextActive
}

/**
 * Pure helper to apply the active page's filter, brightness, contrast, and shadow cleanup
 * to every page in [pages] for one-tap batch consistency.
 */
fun applyEnhanceSettingsToAllPages(
    pages: List<com.example.scanner.PendingScanPage>,
    filter: com.example.scanner.ScanFilter,
    brightness: Float,
    contrast: Float,
    shadowCleanEnabled: Boolean,
    shadowStrength: Float = 1f,
    thresholdBias: Float = 0f
): List<com.example.scanner.PendingScanPage> {
    val safeBrightness = brightness.coerceIn(-0.4f, 0.4f)
    val safeContrast = contrast.coerceIn(0.6f, 1.6f)
    val safeShadowStrength = shadowStrength.coerceIn(0.25f, 1f)
    val safeThresholdBias = thresholdBias.coerceIn(-0.25f, 0.25f)
    return pages.map { page ->
        page.copy(
            filter = filter,
            brightness = safeBrightness,
            contrast = safeContrast,
            shadowCleanEnabled = shadowCleanEnabled,
            shadowStrength = safeShadowStrength,
            thresholdBias = safeThresholdBias
        )
    }
}

/**
 * Shared quick management strip for captured pages inside the camera edit flow
 * (CropScreen and EnhanceScreen): reorder left/right, rotate 90°, delete, and jump thumbnails.
 */
@Composable
fun PendingPagesQuickStrip(
    pendingPages: List<PendingScanPage>,
    activePageIndex: Int,
    enabled: Boolean,
    showFilterBadge: Boolean,
    showAiBadge: Boolean,
    testTagPrefix: String,
    onSelectPage: (Int) -> Unit,
    onMovePage: (fromIndex: Int, toIndex: Int) -> Unit,
    onRotateActivePage: () -> Unit,
    onDeletePage: (Int) -> Unit,
    onAddPage: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (pendingPages.isEmpty()) return

    var confirmDeleteLastPage by remember { mutableStateOf(false) }
    val safeActiveIndex = activePageIndex.coerceIn(0, pendingPages.lastIndex)
    val listState = rememberLazyListState()

    LaunchedEffect(safeActiveIndex, pendingPages.size) {
        if (pendingPages.size > 1 && safeActiveIndex in pendingPages.indices) {
            listState.animateScrollToItem((safeActiveIndex - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Compact inline action bar: reorder left/right, active indicator, rotate 90°, delete
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_quick_page_strip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (pendingPages.size > 1) {
                        IconButton(
                            onClick = { onMovePage(safeActiveIndex, safeActiveIndex - 1) },
                            enabled = enabled && safeActiveIndex > 0,
                            modifier = Modifier.testTag("${testTagPrefix}_page_move_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Sayfayı sola taşı",
                                tint = if (enabled && safeActiveIndex > 0) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                        IconButton(
                            onClick = { onMovePage(safeActiveIndex, safeActiveIndex + 1) },
                            enabled = enabled && safeActiveIndex < pendingPages.lastIndex,
                            modifier = Modifier.testTag("${testTagPrefix}_page_move_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Sayfayı sağa taşı",
                                tint = if (enabled && safeActiveIndex < pendingPages.lastIndex) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                    }
                    Text(
                        text = "Sayfa ${safeActiveIndex + 1}/${pendingPages.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ScannerLaserCyan,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(start = if (pendingPages.size > 1) 2.dp else 10.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onAddPage != null) {
                        IconButton(
                            onClick = onAddPage,
                            enabled = enabled,
                            modifier = Modifier.testTag("${testTagPrefix}_add_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = "Yeni sayfa ekle",
                                tint = if (enabled) ScannerLaserCyan else ScannerLaserCyan.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onRotateActivePage,
                        enabled = enabled,
                        modifier = Modifier.testTag("${testTagPrefix}_page_rotate_inline_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                            contentDescription = "Aktif sayfayı 90° döndür",
                            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (pendingPages.size == 1) {
                                confirmDeleteLastPage = true
                            } else {
                                onDeletePage(safeActiveIndex)
                            }
                        },
                        enabled = enabled,
                        modifier = Modifier.testTag("${testTagPrefix}_page_delete_inline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Aktif sayfayı sil",
                            tint = if (enabled) ErrorDark else ErrorDark.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Auto-scrolling thumbnail strip when multiple pages exist
        if (pendingPages.size > 1) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_batch_strip")
            ) {
                itemsIndexed(pendingPages, key = { _, p -> p.id }) { idx, page ->
                    val isActive = idx == safeActiveIndex
                    val thumbPath = if (showFilterBadge) (page.croppedPath ?: page.originalPath) else page.originalPath
                    Box(
                        modifier = Modifier
                            .size(width = 50.dp, height = 62.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                width = if (isActive) 2.5.dp else 1.dp,
                                color = if (isActive) ScannerLaserCyan else Color.White.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable(enabled = enabled) { onSelectPage(idx) }
                            .testTag("${testTagPrefix}_page_thumb_${idx + 1}")
                    ) {
                        AsyncImage(
                            model = File(thumbPath),
                            contentDescription = "Sayfa ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                                .graphicsLayer { rotationZ = page.rotationDegrees.toFloat() }
                        )
                        Surface(
                            color = if (isActive) ScannerLaserCyan else Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(2.dp)
                        ) {
                            Text(
                                text = if (showFilterBadge) {
                                    "${idx + 1}·${page.filter.shortLabel.take(3)}"
                                } else {
                                    "${idx + 1}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) OnOpticalTealDark else Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                            )
                        }
                        if (showAiBadge && page.aiDetected) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "YZ algılandı",
                                tint = ScannerLaserCyan,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmDeleteLastPage) {
        AlertDialog(
            onDismissRequest = { confirmDeleteLastPage = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Son sayfa silinsin mi?", fontWeight = FontWeight.Bold) },
            text = { Text("Bu sayfayı silerseniz tarama oturumundan çıkılıp önceki ekrana dönülür.") },
            dismissButton = {
                TextButton(onClick = { confirmDeleteLastPage = false }) {
                    Text("Vazgeç")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteLastPage = false
                        onDeletePage(safeActiveIndex)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("${testTagPrefix}_confirm_delete_last_page_button")
                ) {
                    Text("Sil ve Çık")
                }
            }
        )
    }
}
