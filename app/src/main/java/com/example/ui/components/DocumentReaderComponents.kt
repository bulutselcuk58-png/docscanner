package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.PageEntity
import com.example.security.VaultSecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ReaderVisualComfortMode(val key: String, val label: String) {
    ORIGINAL("ORIGINAL", "Orijinal"),
    WARM_PAPER("WARM_PAPER", "Sıcak Kağıt"),
    MINT_PAPER("MINT_PAPER", "Mat Yeşil"),
    NIGHT_PAPER("NIGHT_PAPER", "Gece Kağıdı"),
    CRISP_CONTRAST("CRISP_CONTRAST", "Yüksek Kontrast");

    fun next(): ReaderVisualComfortMode = when (this) {
        ORIGINAL -> WARM_PAPER
        WARM_PAPER -> MINT_PAPER
        MINT_PAPER -> NIGHT_PAPER
        NIGHT_PAPER -> CRISP_CONTRAST
        CRISP_CONTRAST -> ORIGINAL
    }

    fun pageSurfaceColor(): Color = when (this) {
        ORIGINAL -> Color.White
        WARM_PAPER -> Color(0xFFFBF6EA)
        MINT_PAPER -> Color(0xFFEDF6F0)
        NIGHT_PAPER -> Color(0xFF1A1D24)
        CRISP_CONTRAST -> Color.White
    }

    fun toColorFilter(): ColorFilter? = when (this) {
        ORIGINAL -> null
        WARM_PAPER -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.00f, 0f, 0f, 0f, 6f,
                    0f, 0.95f, 0f, 0f, 2f,
                    0f, 0f, 0.84f, 0f, -4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        MINT_PAPER -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.92f, 0f, 0f, 0f, 0f,
                    0f, 0.98f, 0f, 0f, 4f,
                    0f, 0f, 0.93f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        NIGHT_PAPER -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.84f, 0f, 0f, 0f, 238f,
                    0f, -0.84f, 0f, 0f, 236f,
                    0f, 0f, -0.82f, 0f, 232f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        CRISP_CONTRAST -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.32f, 0f, 0f, 0f, -26f,
                    0f, 1.32f, 0f, 0f, -26f,
                    0f, 0f, 1.32f, 0f, -26f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    companion object {
        fun fromKey(key: String?): ReaderVisualComfortMode =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: ORIGINAL
    }
}

@Composable
fun DocumentOcrSearchPanel(
    extractedText: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onRunBatchOcr: () -> Unit,
    onOpenNotesEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val matchRanges = remember(extractedText, query) {
        findTurkishMatchRanges(
            sourceText = extractedText,
            query = query,
            maxMatches = 250
        )
    }

    var activeMatchIdx by remember(query, extractedText) { mutableIntStateOf(0) }
    if (activeMatchIdx >= matchRanges.size && matchRanges.isNotEmpty()) {
        activeMatchIdx = 0
    }

    val activeRange = matchRanges.getOrNull(activeMatchIdx)
    LaunchedEffect(activeRange, textLayoutResult) {
        val layout = textLayoutResult ?: return@LaunchedEffect
        val range = activeRange ?: return@LaunchedEffect
        if (range.first < extractedText.length) {
            runCatching {
                val rect = layout.getBoundingBox(range.first)
                val targetY = (rect.top - 80f).toInt().coerceAtLeast(0)
                scrollState.animateScrollTo(targetY)
            }
        }
    }

    val activeHighlightBg = MaterialTheme.colorScheme.primary
    val activeHighlightFg = MaterialTheme.colorScheme.onPrimary
    val passiveHighlightBg = MaterialTheme.colorScheme.tertiaryContainer
    val passiveHighlightFg = MaterialTheme.colorScheme.onTertiaryContainer

    val highlightedText = remember(
        extractedText,
        matchRanges,
        activeMatchIdx,
        activeHighlightBg,
        activeHighlightFg,
        passiveHighlightBg,
        passiveHighlightFg
    ) {
        buildAnnotatedString {
            append(extractedText)
            matchRanges.forEachIndexed { i, range ->
                val isCurrent = i == activeMatchIdx
                addStyle(
                    style = SpanStyle(
                        background = if (isCurrent) activeHighlightBg else passiveHighlightBg,
                        color = if (isCurrent) activeHighlightFg else passiveHighlightFg,
                        fontWeight = FontWeight.Bold
                    ),
                    start = range.first,
                    end = (range.last + 1).coerceAtMost(extractedText.length)
                )
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("detail_ocr_search_panel")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Belge metninde kelime veya tutar ara…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("detail_ocr_search_clear")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_ocr_search_input")
                )

                if (matchRanges.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            activeMatchIdx = if (activeMatchIdx <= 0) matchRanges.lastIndex else activeMatchIdx - 1
                        },
                        modifier = Modifier.testTag("detail_ocr_prev_match")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Önceki eşleşme")
                    }
                    IconButton(
                        onClick = {
                            activeMatchIdx = if (activeMatchIdx >= matchRanges.lastIndex) 0 else activeMatchIdx + 1
                        },
                        modifier = Modifier.testTag("detail_ocr_next_match")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Sonraki eşleşme")
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("detail_ocr_search_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı kapat")
                }
            }

            if (extractedText.isBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.TextFields,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Henüz OCR metni çıkarılmamış",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Sayfa içi kelime araması için belge metnini tarayın.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onRunBatchOcr,
                            modifier = Modifier.testTag("detail_ocr_scan_cta")
                        ) {
                            Text("OCR Tara")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val countText = when {
                        query.isBlank() -> "OCR Metni (${extractedText.length} karakter)"
                        matchRanges.isEmpty() -> "\"${query.trim()}\" için eşleşme yok"
                        else -> "${activeMatchIdx + 1} / ${matchRanges.size} eşleşme (Türkçe uyumlu)"
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (query.isNotBlank() && matchRanges.isEmpty()) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_ocr_match_counter")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(
                            onClick = { clipboard.setText(AnnotatedString(extractedText)) },
                            modifier = Modifier.testTag("detail_ocr_copy_all")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kopyala")
                        }
                        TextButton(
                            onClick = onOpenNotesEditor,
                            modifier = Modifier.testTag("detail_ocr_edit_notes")
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Düzenle")
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp, max = 180.dp)
                        .testTag("detail_ocr_search_results_card")
                ) {
                    Text(
                        text = highlightedText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        onTextLayout = { textLayoutResult = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(12.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun ReaderQuickToolbar(
    comfortMode: ReaderVisualComfortMode,
    hasOcrText: Boolean,
    isSearchOpen: Boolean,
    onToggleSearch: () -> Unit,
    onCycleComfortMode: () -> Unit,
    onOpenFullscreenReader: () -> Unit,
    onCopyOcrText: (() -> Unit)? = null,
    onOpenPageOcr: (() -> Unit)? = null,
    onOpenAnnotatePage: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = isSearchOpen,
                    onClick = onToggleSearch,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            text = if (hasOcrText) "Metinde Ara" else "OCR & Ara",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("detail_quick_search_chip")
                )
                if (hasOcrText && onCopyOcrText != null) {
                    FilterChip(
                        selected = false,
                        onClick = onCopyOcrText,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "OCR Kopyala",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("detail_quick_copy_ocr_chip")
                    )
                }
                if (onOpenPageOcr != null) {
                    FilterChip(
                        selected = false,
                        onClick = onOpenPageOcr,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.TextFields,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Sayfa OCR",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("detail_quick_page_ocr_chip")
                    )
                }
                if (onOpenAnnotatePage != null) {
                    FilterChip(
                        selected = false,
                        onClick = onOpenAnnotatePage,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Draw,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Çizim",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("detail_quick_annotate_chip")
                    )
                }
                FilterChip(
                    selected = comfortMode != ReaderVisualComfortMode.ORIGINAL,
                    onClick = onCycleComfortMode,
                    leadingIcon = { Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            text = comfortMode.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("detail_reading_comfort_chip")
                )
            }
            Surface(
                onClick = onOpenFullscreenReader,
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.testTag("detail_fullscreen_reader_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Okuma Modu",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun FullscreenSwipeReaderDialog(
    pages: List<PageEntity>,
    initialPageIndex: Int,
    extractedText: String,
    initialComfortMode: ReaderVisualComfortMode,
    onComfortModeChange: (ReaderVisualComfortMode) -> Unit,
    onDismiss: () -> Unit
) {
    if (pages.isEmpty()) return
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val safeStart = initialPageIndex.coerceIn(0, pages.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { pages.size })

    var currentScale by remember(pagerState.currentPage) { mutableFloatStateOf(1f) }
    var rotationQuarterTurns by remember(pagerState.currentPage) { mutableIntStateOf(0) }
    var showOcrDrawer by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val readerBg = when (initialComfortMode) {
            ReaderVisualComfortMode.WARM_PAPER -> Color(0xFF1F1B14)
            ReaderVisualComfortMode.MINT_PAPER -> Color(0xFF111D18)
            ReaderVisualComfortMode.NIGHT_PAPER -> Color(0xFF0A0C10)
            else -> Color(0xFF0B0F17)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(readerBg)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = currentScale <= 1.05f,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("fullscreen_reader_pager")
            ) { pageIndex ->
                val page = pages[pageIndex]
                val readablePath by produceState<String?>(initialValue = null, page.processedPath) {
                    value = withContext(Dispatchers.IO) {
                        VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                    }
                }
                var scale by remember(page.id) { mutableFloatStateOf(1f) }
                var offsetX by remember(page.id) { mutableFloatStateOf(0f) }
                var offsetY by remember(page.id) { mutableFloatStateOf(0f) }

                LaunchedEffect(scale, pagerState.currentPage) {
                    if (pagerState.currentPage == pageIndex) {
                        currentScale = scale
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page.id) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.1f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        scale = 2.2f
                                    }
                                    if (pagerState.currentPage == pageIndex) currentScale = scale
                                }
                            )
                        }
                        .pointerInput(page.id) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                if (newScale > 1.02f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                                if (pagerState.currentPage == pageIndex) currentScale = scale
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (readablePath != null) {
                        AsyncImage(
                            model = File(readablePath!!),
                            contentDescription = "Tam ekran okuma sayfası ${pageIndex + 1}",
                            contentScale = ContentScale.Fit,
                            colorFilter = initialComfortMode.toColorFilter(),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 72.dp)
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY,
                                    rotationZ = if (pagerState.currentPage == pageIndex) rotationQuarterTurns * 90f else 0f
                                )
                        )
                    } else {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }

            // Top Floating Reader Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Sayfa ${pagerState.currentPage + 1} / ${pages.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onComfortModeChange(initialComfortMode.next()) },
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("reader_comfort_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = "Okuma modu",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = initialComfortMode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = { rotationQuarterTurns = (rotationQuarterTurns + 1) % 4 },
                            modifier = Modifier.testTag("reader_rotate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RotateRight,
                                contentDescription = "Görünümü 90 derece döndür",
                                tint = Color.White
                            )
                        }
                    }

                    if (extractedText.isNotBlank()) {
                        Surface(
                            color = if (showOcrDrawer) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.68f),
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = { showOcrDrawer = !showOcrDrawer },
                                modifier = Modifier.testTag("reader_ocr_drawer_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = "OCR metnini göster",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("reader_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Okuma modunu kapat",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Bottom Pager Navigation + Optional OCR Text Drawer
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = showOcrDrawer && extractedText.isNotBlank(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .testTag("reader_ocr_drawer_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Belge OCR Metni",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { clipboard.setText(AnnotatedString(extractedText)) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Kopyala")
                                }
                            }
                            Text(
                                text = extractedText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                    }
                }

                if (pages.size > 1) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                                    scope.launch { pagerState.animateScrollToPage(prev) }
                                },
                                enabled = pagerState.currentPage > 0,
                                modifier = Modifier.testTag("reader_prev_page_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Önceki sayfa",
                                    tint = if (pagerState.currentPage > 0) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                            Text(
                                text = "Çift dokun yakınlaştır • Kaydır geç",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            IconButton(
                                onClick = {
                                    val next = (pagerState.currentPage + 1).coerceAtMost(pages.lastIndex)
                                    scope.launch { pagerState.animateScrollToPage(next) }
                                },
                                enabled = pagerState.currentPage < pages.lastIndex,
                                modifier = Modifier.testTag("reader_next_page_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Sonraki sayfa",
                                    tint = if (pagerState.currentPage < pages.lastIndex) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "Çift dokun veya iki parmakla yakınlaştır",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
