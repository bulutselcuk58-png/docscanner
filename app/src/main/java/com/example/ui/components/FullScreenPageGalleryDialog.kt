package com.example.ui.components

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.safeCopyPlainText
import com.example.data.DocumentWithPages
import com.example.data.PageEntity
import com.example.ui.theme.StudioBackgroundDark
import com.example.ui.theme.StudioSurfaceDark
import com.example.ui.theme.StudioSurfaceVariantDark
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun FullScreenPageGalleryDialog(
    doc: DocumentWithPages,
    initialPageIndex: Int = 0,
    searchQuery: String = "",
    onRotatePage: ((PageEntity) -> Unit)? = null,
    onAppendRescanPage: (() -> Unit)? = null,
    onCleanupMissingPages: (() -> Unit)? = null,
    onOpenDetail: () -> Unit,
    onDismiss: () -> Unit
) {
    val sortedPages = remember(doc.document.id, doc.pages) { doc.sortedPages }
    val pageCount = sortedPages.size.coerceAtLeast(1)
    val clampedInitial = initialPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = clampedInitial) { pageCount }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current

    var currentZoomScale by remember { mutableFloatStateOf(1f) }
    var zoomResetTrigger by remember(pagerState.currentPage) { mutableIntStateOf(0) }
    var showOcrSheet by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        currentZoomScale = 1f
    }

    val activePage = sortedPages.getOrNull(pagerState.currentPage)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = StudioBackgroundDark,
            modifier = Modifier
                .fillMaxSize()
                .testTag("fullscreen_page_gallery_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Overlay Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("fullscreen_gallery_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Galeriyi kapat",
                            tint = Color.White
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.document.title.ifBlank { "Adsız Belge" },
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val badgeSuffix = if (activePage != null) {
                            val rot = if (activePage.rotationDegrees != 0) " • ${activePage.rotationDegrees}°" else ""
                            " • ${formatScanFilterBadge(activePage.filterName)}$rot"
                        } else {
                            ""
                        }
                        Text(
                            text = "Sayfa ${pagerState.currentPage + 1} / $pageCount$badgeSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (activePage != null && onRotatePage != null && resolvePageThumbnailPath(activePage) != null) {
                        IconButton(
                            onClick = { onRotatePage(activePage) },
                            modifier = Modifier.testTag("fullscreen_gallery_rotate_page")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Sayfayı 90° döndür",
                                tint = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = { showOcrSheet = true },
                        modifier = Modifier.testTag("fullscreen_gallery_ocr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextFields,
                            contentDescription = "OCR metnini görüntüle",
                            tint = if (doc.document.extractedText.isNotBlank()) Color.White else Color.White.copy(alpha = 0.55f)
                        )
                    }

                    if (currentZoomScale > 1.05f) {
                        IconButton(
                            onClick = {
                                currentZoomScale = 1f
                                zoomResetTrigger++
                            },
                            modifier = Modifier.testTag("fullscreen_gallery_reset_zoom")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Yakınlaştırmayı sıfırla",
                                tint = Color.White
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenDetail()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("fullscreen_gallery_open_detail")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Düzenle", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Pager with Pinch & Double-Tap Zoom
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = currentZoomScale <= 1.05f,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("fullscreen_gallery_pager")
                    ) { pageIndex ->
                        val page = sortedPages.getOrNull(pageIndex)
                        val imagePath = remember(page, page?.processedPath, page?.rotationDegrees, doc.coverPath) {
                            if (page != null) {
                                resolvePageThumbnailPath(page)
                            } else {
                                doc.coverPath?.takeIf { File(it).exists() }
                            }
                        }

                        ZoomableDocumentContainer(
                            resetKey = Triple(pageIndex, zoomResetTrigger, page?.rotationDegrees),
                            maxScale = 5f,
                            doubleTapScale = 2.6f,
                            showZoomControlsOverlay = false,
                            testTagPrefix = "fullscreen_gallery_zoom_$pageIndex",
                            onScaleChange = { newScale ->
                                if (pageIndex == pagerState.currentPage) {
                                    currentZoomScale = newScale
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (imagePath != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(File(imagePath))
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "${doc.document.title} sayfa ${pageIndex + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Text(
                                        text = "Sayfa ${pageIndex + 1} görseli cihazda bulunamadı",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (onAppendRescanPage != null) {
                                            Button(
                                                onClick = {
                                                    onDismiss()
                                                    onAppendRescanPage()
                                                },
                                                modifier = Modifier.testTag("fullscreen_gallery_rescan_page")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CameraAlt,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Yeniden Tara")
                                            }
                                        }
                                        if (onCleanupMissingPages != null) {
                                            OutlinedButton(
                                                onClick = onCleanupMissingPages,
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                modifier = Modifier.testTag("fullscreen_gallery_cleanup_missing")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CleaningServices,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Kayıp Kaydı Temizle")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom-right quick zoom status indicator
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (currentZoomScale > 1.05f) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (currentZoomScale > 1.05f) {
                                    "${String.format(Locale.US, "%.1f", currentZoomScale)}x • Çift dokunuş sıfırlar"
                                } else {
                                    "Çift dokunuş veya sıkıştırarak yakınlaştır"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                // Bottom Page Thumbnail Strip
                if (sortedPages.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioSurfaceDark)
                            .testTag("fullscreen_gallery_thumb_strip")
                    ) {
                        itemsIndexed(sortedPages, key = { idx, page -> "${page.id}_$idx" }) { index, page ->
                            val thumbPath = resolvePageThumbnailPath(page)
                            val isSelected = index == pagerState.currentPage
                            Surface(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = StudioSurfaceVariantDark,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .size(width = 52.dp, height = 70.dp)
                                    .testTag("fullscreen_gallery_thumb_$index")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (thumbPath != null) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(File(thumbPath))
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = "Sayfa ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.5f),
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(20.dp)
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(3.dp)
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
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

    if (showOcrSheet) {
        val rawOcr = doc.document.extractedText.trim()
        val hlColor = MaterialTheme.colorScheme.onTertiaryContainer
        val hlBg = MaterialTheme.colorScheme.tertiaryContainer
        val highlightedOcr = remember(rawOcr, searchQuery, hlColor, hlBg) {
            if (rawOcr.isBlank() || searchQuery.isBlank()) {
                null
            } else {
                val ranges = findTurkishMatchRanges(rawOcr, searchQuery)
                if (ranges.isEmpty()) {
                    null
                } else {
                    buildAnnotatedString {
                        append(rawOcr)
                        ranges.forEach { range ->
                            val start = range.first.coerceIn(0, rawOcr.length)
                            val end = (range.last + 1).coerceIn(start, rawOcr.length)
                            if (start < end) {
                                addStyle(
                                    style = SpanStyle(
                                        fontWeight = FontWeight.Bold,
                                        color = hlColor,
                                        background = hlBg
                                    ),
                                    start = start,
                                    end = end
                                )
                            }
                        }
                    }
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showOcrSheet = false },
            title = { Text("OCR & Belge Metni") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rawOcr.isBlank()) {
                        Text(
                            text = "Bu belge için henüz OCR metni çıkarılmamış.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (highlightedOcr != null) {
                        Text(
                            text = highlightedOcr,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            text = rawOcr,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                if (rawOcr.isNotBlank()) {
                    Button(
                        onClick = {
                            scope.launch {
                                safeCopyPlainText(context, clipboard, "OCR Metni", rawOcr, "Tam Ekran Galeri OCR Kopyalama")
                            }
                            Toast.makeText(context, "OCR metni panoya kopyalandı", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("fullscreen_gallery_copy_ocr")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kopyala")
                    }
                } else {
                    Button(
                        onClick = {
                            showOcrSheet = false
                            onDismiss()
                            onOpenDetail()
                        }
                    ) {
                        Text("Belgeyi Aç")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showOcrSheet = false }) { Text("Kapat") }
            }
        )
    }
}
