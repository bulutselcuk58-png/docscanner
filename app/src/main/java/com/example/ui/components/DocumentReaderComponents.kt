package com.example.ui.components

import android.content.ClipData
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AssistChip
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
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.data.PageEntity
import com.example.scanner.PdfExporter
import com.example.scanner.ScanFilter
import com.example.security.VaultSecurityManager
import com.example.ui.theme.ReaderMintBg
import com.example.ui.theme.ReaderMintPaper
import com.example.ui.theme.ReaderNightPaper
import com.example.ui.theme.ReaderWarmBg
import com.example.ui.theme.ReaderWarmPaper
import com.example.ui.theme.StudioBackgroundDark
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
        WARM_PAPER -> ReaderWarmPaper
        MINT_PAPER -> ReaderMintPaper
        NIGHT_PAPER -> ReaderNightPaper
        CRISP_CONTRAST -> Color.White
    }

    fun toMatrixValues(): FloatArray? = when (this) {
        ORIGINAL -> null
        WARM_PAPER -> floatArrayOf(
            1.00f, 0f, 0f, 0f, 6f,
            0f, 0.95f, 0f, 0f, 2f,
            0f, 0f, 0.84f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f
        )
        MINT_PAPER -> floatArrayOf(
            0.92f, 0f, 0f, 0f, 0f,
            0f, 0.98f, 0f, 0f, 4f,
            0f, 0f, 0.93f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        NIGHT_PAPER -> floatArrayOf(
            -0.84f, 0f, 0f, 0f, 238f,
            0f, -0.84f, 0f, 0f, 236f,
            0f, 0f, -0.82f, 0f, 232f,
            0f, 0f, 0f, 1f, 0f
        )
        CRISP_CONTRAST -> floatArrayOf(
            1.32f, 0f, 0f, 0f, -26f,
            0f, 1.32f, 0f, 0f, -26f,
            0f, 0f, 1.32f, 0f, -26f,
            0f, 0f, 0f, 1f, 0f
        )
    }

    fun toColorFilter(): ColorFilter? = toMatrixValues()?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }

    companion object {
        fun fromKey(key: String?): ReaderVisualComfortMode =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: ORIGINAL
    }
}

data class PageOcrSearchHit(
    val pageIndex: Int,
    val pageNumber: Int,
    val matchCountOnPage: Int,
    val snippet: String
)

fun findCrossPageOcrHits(
    pages: List<PageEntity>,
    docExtractedText: String,
    perPagePlainTexts: Map<Long, String>,
    query: String
): List<PageOcrSearchHit> {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || pages.isEmpty()) return emptyList()
    val fallbackSplits = PdfExporter.splitOcrTextForPages(docExtractedText, pages.size)
    return pages.mapIndexedNotNull { index, page ->
        val cachedText = perPagePlainTexts[page.id]?.takeIf { it.isNotBlank() }
        val pageText = cachedText ?: fallbackSplits.getOrElse(index) { "" }
        if (pageText.isBlank()) return@mapIndexedNotNull null
        val ranges = findTurkishMatchRanges(pageText, cleanQuery, maxMatches = 120)
        if (ranges.isEmpty()) return@mapIndexedNotNull null
        val firstRange = ranges.first()
        val snippetLine = extractActiveOcrMatchLine(pageText, firstRange)
            .ifBlank { pageText.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty() }
            .trim()
            .take(72)
        PageOcrSearchHit(
            pageIndex = index,
            pageNumber = index + 1,
            matchCountOnPage = ranges.size,
            snippet = snippetLine
        )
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
    modifier: Modifier = Modifier,
    pageHits: List<PageOcrSearchHit> = emptyList(),
    activePageHitIndex: Int = 0,
    onSelectPageHit: ((Int) -> Unit)? = null
) {
    val readerContext = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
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
                            activeMatchIdx = stepOcrMatchIndex(activeMatchIdx, matchRanges.size, -1)
                        },
                        modifier = Modifier.testTag("detail_ocr_prev_match")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Önceki eşleşme")
                    }
                    IconButton(
                        onClick = {
                            activeMatchIdx = stepOcrMatchIndex(activeMatchIdx, matchRanges.size, 1)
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
                            onClick = {
                                clipboardScope.launch {
                                    safeCopyPlainText(readerContext, clipboard, "OCR metni", extractedText, "Okuyucu OCR Kopyalama")
                                }
                            },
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

                if (query.isNotBlank() && matchRanges.isNotEmpty()) {
                    val matchingLines = remember(extractedText, query) {
                        extractMatchingOcrLines(extractedText, query)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = {
                                val line = extractActiveOcrMatchLine(extractedText, matchRanges.getOrNull(activeMatchIdx))
                                if (line.isNotBlank()) {
                                    clipboardScope.launch {
                                        safeCopyPlainText(
                                            context = readerContext,
                                            clipboard = clipboard,
                                            label = "OCR Eşleşen Satır",
                                            text = line,
                                            source = "Okuyucu Satır Kopyalama",
                                            onSuccess = {
                                                Toast.makeText(readerContext, "Eşleşen satır kopyalandı", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            },
                            label = { Text("Satırı Kopyala", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("detail_ocr_copy_active_line")
                        )
                        if (matchingLines.isNotEmpty()) {
                            AssistChip(
                                onClick = {
                                    val all = formatMatchingOcrLinesForCopy(extractedText, query)
                                    if (all.isNotBlank()) {
                                        clipboardScope.launch {
                                            safeCopyPlainText(
                                                context = readerContext,
                                                clipboard = clipboard,
                                                label = "OCR Eşleşen Satırlar",
                                                text = all,
                                                source = "Okuyucu Eşleşme Kopyalama",
                                                onSuccess = {
                                                    Toast.makeText(
                                                        readerContext,
                                                        "${matchingLines.size} eşleşen satır kopyalandı",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            )
                                        }
                                    }
                                },
                                label = { Text("Eşleşenleri Kopyala (${matchingLines.size})", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("detail_ocr_copy_matching_lines")
                            )
                        }
                    }
                }

                if (query.isNotBlank() && pageHits.isNotEmpty() && onSelectPageHit != null) {
                    val safeHitIdx = activePageHitIndex.coerceIn(0, pageHits.lastIndex)
                    val activeHit = pageHits[safeHitIdx]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detail_ocr_cross_page_nav")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = {
                                        onSelectPageHit(stepOcrMatchIndex(safeHitIdx, pageHits.size, -1))
                                    },
                                    enabled = pageHits.size > 1,
                                    modifier = Modifier.testTag("detail_ocr_page_hit_prev")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Önceki eşleşen sayfa",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectPageHit(safeHitIdx) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Sayfa ${activeHit.pageNumber} • ${safeHitIdx + 1} / ${pageHits.size} sayfa (${activeHit.matchCountOnPage} eşleşme)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (activeHit.snippet.isNotBlank()) {
                                        Text(
                                            text = activeHit.snippet,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        onSelectPageHit(stepOcrMatchIndex(safeHitIdx, pageHits.size, 1))
                                    },
                                    enabled = pageHits.size > 1,
                                    modifier = Modifier.testTag("detail_ocr_page_hit_next")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Sonraki eşleşen sayfa",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (pageHits.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(bottom = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pageHits.take(12).forEachIndexed { hitIdx, hit ->
                                        val isCurrentHit = hitIdx == safeHitIdx
                                        FilterChip(
                                            selected = isCurrentHit,
                                            onClick = { onSelectPageHit(hitIdx) },
                                            label = {
                                                Text(
                                                    text = "S.${hit.pageNumber} (${hit.matchCountOnPage})",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            modifier = Modifier.testTag("detail_ocr_page_chip_${hit.pageNumber}")
                                        )
                                    }
                                }
                            }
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
                    SelectionContainer {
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
    onExportOcrTxt: (() -> Unit)? = null,
    onOpenPageOcr: (() -> Unit)? = null,
    onOpenAnnotatePage: (() -> Unit)? = null,
    isTextSelectActive: Boolean = false,
    onToggleTextSelect: (() -> Unit)? = null,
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
                if (hasOcrText && onExportOcrTxt != null) {
                    FilterChip(
                        selected = false,
                        onClick = onExportOcrTxt,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "TXT Aktar",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("detail_quick_export_txt_chip")
                    )
                }
                if (onToggleTextSelect != null) {
                    FilterChip(
                        selected = isTextSelectActive,
                        onClick = onToggleTextSelect,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.SelectAll,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Metin Seç",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("detail_quick_text_select_chip")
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
    searchQuery: String = "",
    previewFilters: Map<Long, ScanFilter> = emptyMap(),
    previewAdjustments: Map<Long, RealTimeFilterAdjustments> = emptyMap(),
    onPreviewFilterChange: ((pageId: Long, filter: ScanFilter?) -> Unit)? = null,
    onPreviewAdjustmentsChange: ((pageId: Long, adjustments: RealTimeFilterAdjustments?) -> Unit)? = null,
    onCommitFilter: ((filter: ScanFilter, adjustments: RealTimeFilterAdjustments, targetPageId: Long?) -> Unit)? = null,
    isApplyingFilter: Boolean = false,
    applyingProgressLabel: String? = null,
    canUndoLastFilter: Boolean = false,
    onUndoLastFilter: (() -> Unit)? = null,
    customPresets: List<CustomEnhancePreset> = emptyList(),
    onApplyCustomPreset: ((pageId: Long, preset: CustomEnhancePreset) -> Unit)? = null,
    onSaveCustomPreset: ((name: String, filter: ScanFilter, adjustments: RealTimeFilterAdjustments) -> Unit)? = null,
    onAutoExtractedPageText: ((page: PageEntity, pageNumber: Int, plainText: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    if (pages.isEmpty()) return
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val safeStart = initialPageIndex.coerceIn(0, pages.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { pages.size })

    var currentScale by remember(pagerState.currentPage) { mutableFloatStateOf(1f) }
    var rotationQuarterTurns by remember(pagerState.currentPage) { mutableIntStateOf(0) }
    var showOcrDrawer by remember { mutableStateOf(false) }
    var showFilterStrip by remember { mutableStateOf(false) }
    var showSlidersPanel by remember { mutableStateOf(false) }
    var compareEnabled by remember { mutableStateOf(false) }
    var splitRatio by remember { mutableFloatStateOf(0.5f) }
    var textSelectMode by remember { mutableStateOf(false) }
    val ocrCacheByPageKey = remember { mutableStateMapOf<String, ViewerOcrExtractionResult>() }
    val extractingKeys = remember { mutableStateMapOf<String, Boolean>() }
    val selectedLinesByPageId = remember { mutableStateMapOf<Long, Set<Int>>() }

    val activePage = pages.getOrNull(pagerState.currentPage)
    val activeSavedFilter = parseScanFilterName(activePage?.filterName)
    val activePreviewFilter = activePage?.let { previewFilters[it.id] }
    val activeAdjustments = activePage?.let { previewAdjustments[it.id] } ?: RealTimeFilterAdjustments()
    val activeSelectedFilter = activePreviewFilter ?: activeSavedFilter
    val activeHasPendingChange = (activePreviewFilter != null && activePreviewFilter != activeSavedFilter) || !activeAdjustments.isDefault
    val activeReadablePath by produceState<String?>(initialValue = null, activePage?.processedPath) {
        val path = activePage?.processedPath
        value = if (path != null) {
            withContext(Dispatchers.IO) {
                VaultSecurityManager.resolveReadablePath(context, path)
            }
        } else null
    }
    val activePageCacheKey = activePage?.let { "${it.id}_${it.processedPath}" }
    val activeOcrResult = activePageCacheKey?.let { ocrCacheByPageKey[it] }
    val activeSelectableLines = remember(activeOcrResult) {
        buildViewerSelectableLines(activeOcrResult?.layer?.blocks.orEmpty())
    }
    val isActiveExtracting = activePageCacheKey != null && extractingKeys[activePageCacheKey] == true
    val activeSelectedLineIndices = activePage?.let { selectedLinesByPageId[it.id] }.orEmpty()
    val activeDetectedEntities = remember(activeSelectableLines, activeSelectedLineIndices) {
        val entitySourceText = if (activeSelectedLineIndices.isNotEmpty()) {
            formatSelectedLinesForCopy(activeSelectableLines, activeSelectedLineIndices)
        } else {
            activeSelectableLines.joinToString("\n") { it.text }
        }
        extractViewerEntities(entitySourceText)
    }
    val effectiveOcrText = remember(extractedText, activeOcrResult) {
        extractedText.ifBlank { activeOcrResult?.layer?.plainText.orEmpty() }
    }
    val cachedPlainTextsByPageId = pages.mapNotNull { p ->
        ocrCacheByPageKey["${p.id}_${p.processedPath}"]?.layer?.plainText?.let { p.id to it }
    }.toMap()
    val readerPageHits = findCrossPageOcrHits(
        pages = pages,
        docExtractedText = extractedText,
        perPagePlainTexts = cachedPlainTextsByPageId,
        query = searchQuery
    )
    var activeReaderHitIndex by remember(searchQuery, readerPageHits.size) { mutableIntStateOf(0) }
    LaunchedEffect(pagerState.currentPage, readerPageHits) {
        val matchingHitIdx = readerPageHits.indexOfFirst { it.pageIndex == pagerState.currentPage }
        if (matchingHitIdx >= 0) {
            activeReaderHitIndex = matchingHitIdx
        }
    }

    // Automatically run on-device ML Kit text recognition for every viewed page in the reader
    LaunchedEffect(activePage?.id, activeReadablePath) {
        val page = activePage ?: return@LaunchedEffect
        val resolved = activeReadablePath ?: return@LaunchedEffect
        val key = "${page.id}_${page.processedPath}"
        if (ocrCacheByPageKey.containsKey(key) || extractingKeys[key] == true) return@LaunchedEffect
        extractingKeys[key] = true
        try {
            val result = extractViewerSelectableLayerFromPath(context, resolved)
            ocrCacheByPageKey[key] = result
            val pageText = result.layer.plainText.trim()
            if (pageText.isNotBlank()) {
                onAutoExtractedPageText?.invoke(page, pagerState.currentPage + 1, pageText)
            }
        } finally {
            extractingKeys.remove(key)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val readerBg = when (initialComfortMode) {
            ReaderVisualComfortMode.WARM_PAPER -> ReaderWarmBg
            ReaderVisualComfortMode.MINT_PAPER -> ReaderMintBg
            ReaderVisualComfortMode.NIGHT_PAPER -> StudioBackgroundDark
            else -> StudioBackgroundDark
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(readerBg)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = currentScale <= 1.05f && !textSelectMode,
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
                val savedFilter = parseScanFilterName(page.filterName)
                val effectivePreviewFilter = resolveEffectivePreviewFilter(
                    savedFilter = savedFilter,
                    previewFilter = previewFilters[page.id]
                )
                val pageAdjustments = previewAdjustments[page.id] ?: RealTimeFilterAdjustments()
                val pageHasPending = effectivePreviewFilter != null || !pageAdjustments.isDefault
                val composedColorFilter = remember(effectivePreviewFilter, pageAdjustments, initialComfortMode) {
                    buildScanFilterColorFilter(
                        filter = effectivePreviewFilter,
                        adjustments = pageAdjustments,
                        secondaryMatrix = initialComfortMode.toMatrixValues()
                    )
                }
                val baselineColorFilter = remember(initialComfortMode) {
                    initialComfortMode.toColorFilter()
                }
                val pageOcrKey = "${page.id}_${page.processedPath}"
                val pageOcrResult = ocrCacheByPageKey[pageOcrKey]
                val pageLines = remember(pageOcrResult) {
                    buildViewerSelectableLines(pageOcrResult?.layer?.blocks.orEmpty())
                }
                val pageSearchMatches = remember(pageLines, searchQuery) {
                    findMatchingLineIndices(pageLines, searchQuery)
                }
                val pageSelectedLines = selectedLinesByPageId[page.id].orEmpty()
                var pageBoxSize by remember { mutableStateOf(IntSize.Zero) }
                val contentPadX = with(density) { 10.dp.toPx() }
                val contentPadY = with(density) { 72.dp.toPx() }

                ZoomableDocumentContainer(
                    resetKey = Triple(page.id, pagerState.currentPage, rotationQuarterTurns),
                    maxScale = 5f,
                    doubleTapScale = 2.6f,
                    enableDoubleTap = !textSelectMode,
                    enableSingleFingerPan = !textSelectMode,
                    showZoomControlsOverlay = true,
                    controlsPadding = PaddingValues(
                        end = 14.dp,
                        bottom = when {
                            showFilterStrip -> 190.dp
                            textSelectMode -> 166.dp
                            else -> 92.dp
                        }
                    ),
                    testTagPrefix = "reader_zoom",
                    onScaleChange = { newScale ->
                        if (pagerState.currentPage == pageIndex) {
                            currentScale = newScale
                        }
                    },
                    onLongPress = if (!textSelectMode && pageOcrResult != null && pageLines.isNotEmpty() && rotationQuarterTurns % 4 == 0) {
                        { pressOffset ->
                            val hitIdx = findLineIndexAtContainerPoint(
                                lines = pageLines,
                                offsetX = pressOffset.x - contentPadX,
                                offsetY = pressOffset.y - contentPadY,
                                containerWidth = pageBoxSize.width.toFloat(),
                                containerHeight = pageBoxSize.height.toFloat(),
                                imageWidth = pageOcrResult.imageWidth,
                                imageHeight = pageOcrResult.imageHeight,
                                useFitBounds = true
                            )
                            textSelectMode = true
                            if (hitIdx != null) {
                                selectedLinesByPageId[page.id] = setOf(hitIdx)
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (readablePath != null) {
                        val contentBoxModifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 72.dp)
                            .onSizeChanged { pageBoxSize = it }
                            .graphicsLayer(
                                rotationZ = if (pagerState.currentPage == pageIndex) rotationQuarterTurns * 90f else 0f
                            )
                        Box(modifier = contentBoxModifier) {
                            if (compareEnabled && pageHasPending && pagerState.currentPage == pageIndex) {
                                SplitCompareDocumentImage(
                                    imageFile = File(readablePath!!),
                                    contentDescription = "Tam ekran okuma sayfası ${pageIndex + 1}",
                                    beforeColorFilter = baselineColorFilter,
                                    afterColorFilter = composedColorFilter,
                                    splitRatio = splitRatio,
                                    onSplitRatioChange = { splitRatio = it },
                                    contentScale = ContentScale.Fit,
                                    testTagPrefix = "reader_split_compare",
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = File(readablePath!!),
                                    contentDescription = "Tam ekran okuma sayfası ${pageIndex + 1}",
                                    contentScale = ContentScale.Fit,
                                    colorFilter = composedColorFilter,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if ((textSelectMode || pageSearchMatches.isNotEmpty()) && pagerState.currentPage == pageIndex && pageOcrResult != null) {
                                ViewerSelectableTextOverlay(
                                    lines = pageLines,
                                    selectedLineIndices = pageSelectedLines,
                                    enabled = textSelectMode && rotationQuarterTurns % 4 == 0,
                                    imageWidth = pageOcrResult.imageWidth,
                                    imageHeight = pageOcrResult.imageHeight,
                                    useFitBounds = true,
                                    searchMatchedLineIndices = pageSearchMatches,
                                    onToggleLine = { idx ->
                                        val cur = selectedLinesByPageId[page.id].orEmpty()
                                        selectedLinesByPageId[page.id] = if (idx in cur) cur - idx else cur + idx
                                    },
                                    onSelectRange = { range ->
                                        selectedLinesByPageId[page.id] = range
                                    },
                                    testTagPrefix = "reader_selectable_text"
                                )
                            }
                        }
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

                    if (onPreviewFilterChange != null) {
                        Surface(
                            color = if (showFilterStrip || activePreviewFilter != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Black.copy(alpha = 0.68f)
                            },
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = { showFilterStrip = !showFilterStrip },
                                modifier = Modifier.testTag("reader_filter_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = "Gerçek zamanlı filtreleri göster",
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
                            onClick = { rotationQuarterTurns = (rotationQuarterTurns + 1) % 4 },
                            modifier = Modifier.testTag("reader_rotate_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Görünümü 90 derece döndür",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        color = if (textSelectMode) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.68f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = { textSelectMode = !textSelectMode },
                            modifier = Modifier.testTag("reader_text_select_toggle")
                        ) {
                            if (isActiveExtracting && !textSelectMode) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.SelectAll,
                                    contentDescription = if (textSelectMode) "Metin seçimini kapat" else "Belgeden metin seç",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    if (effectiveOcrText.isNotBlank()) {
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

            // Bottom Pager Navigation + Optional OCR Text Drawer + Interactive Text Selection Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ViewerTextSelectionActionBar(
                    visible = textSelectMode,
                    isExtracting = isActiveExtracting,
                    totalLineCount = activeSelectableLines.size,
                    selectedLineCount = activeSelectedLineIndices.size,
                    detectedEntities = activeDetectedEntities,
                    onCopySelected = {
                        val selectedText = formatSelectedLinesForCopy(
                            lines = activeSelectableLines,
                            selectedIndices = activeSelectedLineIndices
                        )
                        if (selectedText.isNotBlank()) {
                            scope.launch {
                                safeCopyPlainText(
                                    context = context,
                                    clipboard = clipboard,
                                    label = "Seçilen Belge Metni",
                                    text = selectedText,
                                    source = "Okuyucu Metin Seçimi",
                                    onSuccess = {
                                        Toast.makeText(context, "Seçilen metin panoya kopyalandı", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    },
                    onSelectAll = {
                        val pageId = activePage?.id ?: return@ViewerTextSelectionActionBar
                        selectedLinesByPageId[pageId] = activeSelectableLines.map { it.index }.toSet()
                    },
                    onClearOrClose = {
                        val pageId = activePage?.id
                        if (pageId != null && activeSelectedLineIndices.isNotEmpty()) {
                            selectedLinesByPageId.remove(pageId)
                        } else {
                            textSelectMode = false
                        }
                    },
                    darkHud = true,
                    testTagPrefix = "reader_text_select"
                )

                AnimatedVisibility(
                    visible = showOcrDrawer && effectiveOcrText.isNotBlank(),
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
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            safeCopyPlainText(
                                                context = context,
                                                clipboard = clipboard,
                                                label = "OCR metni",
                                                text = effectiveOcrText,
                                                source = "Tam Ekran Okuyucu OCR Kopyalama",
                                                onSuccess = {
                                                    Toast.makeText(context, "OCR metni panoya kopyalandı", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Kopyala")
                                }
                            }
                            SelectionContainer {
                                Text(
                                    text = effectiveOcrText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showFilterStrip && activePage != null && onPreviewFilterChange != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    if (activePage != null && onPreviewFilterChange != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.78f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RealTimeFilterStrip(
                                selectedFilter = activeSelectedFilter,
                                onSelectFilter = { chosen ->
                                    onPreviewFilterChange(
                                        activePage.id,
                                        if (chosen == activeSavedFilter) null else chosen
                                    )
                                },
                                darkHud = true,
                                thumbnailPath = activeReadablePath,
                                adjustments = activeAdjustments,
                                showAdjustmentsPanel = showSlidersPanel,
                                onToggleAdjustmentsPanel = if (onPreviewAdjustmentsChange != null) {
                                    { showSlidersPanel = !showSlidersPanel }
                                } else null,
                                onAdjustmentsChange = if (onPreviewAdjustmentsChange != null) {
                                    { next ->
                                        onPreviewAdjustmentsChange(
                                            activePage.id,
                                            if (next.isDefault) null else next
                                        )
                                    }
                                } else null,
                                compareEnabled = compareEnabled,
                                onToggleCompare = { compareEnabled = !compareEnabled },
                                hasPendingChange = activeHasPendingChange,
                                totalPageCount = pages.size,
                                isApplying = isApplyingFilter,
                                applyingProgressLabel = applyingProgressLabel,
                                canUndoLastFilter = canUndoLastFilter,
                                onUndoLastFilter = onUndoLastFilter,
                                onApplyCurrentPage = if (onCommitFilter != null && activeHasPendingChange) {
                                    {
                                        compareEnabled = false
                                        onCommitFilter(activeSelectedFilter, activeAdjustments, activePage.id)
                                    }
                                } else null,
                                onApplyAllPages = if (onCommitFilter != null && activeHasPendingChange && pages.size > 1) {
                                    {
                                        compareEnabled = false
                                        onCommitFilter(activeSelectedFilter, activeAdjustments, null)
                                    }
                                } else null,
                                onResetPreview = {
                                    compareEnabled = false
                                    onPreviewFilterChange(activePage.id, null)
                                    onPreviewAdjustmentsChange?.invoke(activePage.id, null)
                                },
                                customPresets = customPresets,
                                onApplyCustomPreset = if (onApplyCustomPreset != null) {
                                    { preset -> onApplyCustomPreset(activePage.id, preset) }
                                } else null,
                                onSaveCustomPreset = onSaveCustomPreset,
                                testTagPrefix = "reader_realtime_filter"
                            )
                        }
                    }
                }

                if (searchQuery.isNotBlank() && readerPageHits.isNotEmpty()) {
                    val safeHitIdx = activeReaderHitIndex.coerceIn(0, readerPageHits.lastIndex)
                    val currentHit = readerPageHits[safeHitIdx]
                    Surface(
                        color = Color.Black.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("reader_ocr_match_jump_bar")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val prevIdx = stepOcrMatchIndex(safeHitIdx, readerPageHits.size, -1)
                                    activeReaderHitIndex = prevIdx
                                    val targetPage = readerPageHits[prevIdx].pageIndex
                                    scope.launch { pagerState.animateScrollToPage(targetPage) }
                                },
                                enabled = readerPageHits.size > 1,
                                modifier = Modifier.testTag("reader_ocr_match_prev")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Önceki eşleşen sayfa",
                                    tint = if (readerPageHits.size > 1) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(currentHit.pageIndex) }
                                    }
                                    .padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = "Sayfa ${currentHit.pageNumber} • ${safeHitIdx + 1}/${readerPageHits.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${currentHit.matchCountOnPage} eşleşme: \"${searchQuery.trim()}\"",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val nextIdx = stepOcrMatchIndex(safeHitIdx, readerPageHits.size, 1)
                                    activeReaderHitIndex = nextIdx
                                    val targetPage = readerPageHits[nextIdx].pageIndex
                                    scope.launch { pagerState.animateScrollToPage(targetPage) }
                                },
                                enabled = readerPageHits.size > 1,
                                modifier = Modifier.testTag("reader_ocr_match_next")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Sonraki eşleşen sayfa",
                                    tint = if (readerPageHits.size > 1) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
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
