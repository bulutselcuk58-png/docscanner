package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.safeCopyPlainText
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.OcrTextBlock
import com.example.scanner.OnDeviceOcrEngine
import com.example.scanner.SearchablePdfPageLayer
import com.example.ui.theme.AmberHighlightDark
import com.example.ui.theme.AmberHighlightLight
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Normalized, reading-order line detected by ML Kit Text Recognition for direct in-viewer selection.
 */
data class ViewerSelectableLine(
    val index: Int,
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val centerY: Float get() = (top + bottom) * 0.5f
    val height: Float get() = (bottom - top).coerceAtLeast(0.004f)
}

data class NormalizedContentRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

data class ViewerOcrExtractionResult(
    val layer: SearchablePdfPageLayer = SearchablePdfPageLayer(),
    val imageWidth: Int = 0,
    val imageHeight: Int = 0
)

/**
 * Converts ML Kit [OcrTextBlock] boxes into reading-order [ViewerSelectableLine] items.
 */
fun buildViewerSelectableLines(blocks: List<OcrTextBlock>): List<ViewerSelectableLine> {
    val valid = blocks.filter { b ->
        b.text.isNotBlank() && b.right > b.left && b.bottom > b.top
    }
    if (valid.isEmpty()) return emptyList()

    val sorted = valid.sortedWith { a, b ->
        val aMidY = (a.top + a.bottom) * 0.5f
        val bMidY = (b.top + b.bottom) * 0.5f
        val rowTol = max(a.bottom - a.top, b.bottom - b.top) * 0.45f
        if (abs(aMidY - bMidY) <= rowTol) {
            a.left.compareTo(b.left)
        } else {
            aMidY.compareTo(bMidY)
        }
    }

    return sorted.mapIndexed { idx, block ->
        ViewerSelectableLine(
            index = idx,
            text = block.text.trim(),
            left = block.left.coerceIn(0f, 1f),
            top = block.top.coerceIn(0f, 1f),
            right = block.right.coerceIn(0f, 1f),
            bottom = block.bottom.coerceIn(0f, 1f)
        )
    }
}

/**
 * Computes the fitted bitmap bounds inside [containerWidth] x [containerHeight] matching [ContentScale.Fit].
 */
fun computeFittedContentRect(
    containerWidth: Float,
    containerHeight: Float,
    imageWidth: Float,
    imageHeight: Float
): NormalizedContentRect {
    if (containerWidth <= 0f || containerHeight <= 0f) {
        return NormalizedContentRect(0f, 0f, 0f, 0f)
    }
    if (imageWidth <= 0f || imageHeight <= 0f) {
        return NormalizedContentRect(0f, 0f, containerWidth, containerHeight)
    }
    val scale = min(containerWidth / imageWidth, containerHeight / imageHeight)
    val drawnW = imageWidth * scale
    val drawnH = imageHeight * scale
    val left = (containerWidth - drawnW) * 0.5f
    val top = (containerHeight - drawnH) * 0.5f
    return NormalizedContentRect(left = left, top = top, width = drawnW, height = drawnH)
}

/**
 * Finds the best-matching [ViewerSelectableLine.index] for normalized coordinates ([nx], [ny]) in 0..1.
 */
fun findLineIndexAtNormalizedPoint(
    lines: List<ViewerSelectableLine>,
    nx: Float,
    ny: Float,
    hitPadding: Float = 0.016f
): Int? {
    if (lines.isEmpty()) return null
    val exactMatches = lines.filter { line ->
        nx in (line.left - hitPadding)..(line.right + hitPadding) &&
            ny in (line.top - hitPadding)..(line.bottom + hitPadding)
    }
    if (exactMatches.isNotEmpty()) {
        return exactMatches.minByOrNull { line ->
            val cx = (line.left + line.right) * 0.5f
            val cy = (line.top + line.bottom) * 0.5f
            val dx = nx - cx
            val dy = ny - cy
            dx * dx + dy * dy
        }?.index
    }
    return null
}

/**
 * Maps container coordinates ([offsetX], [offsetY]) into normalized image coordinates (0..1) and returns
 * the closest [ViewerSelectableLine.index] within [hitPadding], or null if outside image or no line hits.
 */
fun findLineIndexAtContainerPoint(
    lines: List<ViewerSelectableLine>,
    offsetX: Float,
    offsetY: Float,
    containerWidth: Float,
    containerHeight: Float,
    imageWidth: Int,
    imageHeight: Int,
    useFitBounds: Boolean,
    hitPadding: Float = 0.016f
): Int? {
    if (lines.isEmpty() || containerWidth <= 1f || containerHeight <= 1f) return null
    val rect = if (useFitBounds) {
        computeFittedContentRect(
            containerWidth = containerWidth,
            containerHeight = containerHeight,
            imageWidth = imageWidth.toFloat(),
            imageHeight = imageHeight.toFloat()
        )
    } else {
        NormalizedContentRect(0f, 0f, containerWidth, containerHeight)
    }
    if (rect.width <= 1f || rect.height <= 1f) return null
    val nx = (offsetX - rect.left) / rect.width
    val ny = (offsetY - rect.top) / rect.height
    if (nx !in -0.05f..1.05f || ny !in -0.05f..1.05f) return null
    return findLineIndexAtNormalizedPoint(
        lines = lines,
        nx = nx.coerceIn(0f, 1f),
        ny = ny.coerceIn(0f, 1f),
        hitPadding = hitPadding
    )
}

/**
 * Returns the set of [ViewerSelectableLine.index] values that contain a Turkish case- and diacritic-insensitive
 * match for [query].
 */
fun findMatchingLineIndices(
    lines: List<ViewerSelectableLine>,
    query: String
): Set<Int> {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || lines.isEmpty()) return emptySet()
    return lines.mapNotNull { line ->
        if (findTurkishMatchRanges(line.text, cleanQuery, maxMatches = 1).isNotEmpty()) line.index else null
    }.toSet()
}

enum class ViewerEntityType {
    IBAN,
    PHONE,
    URL,
    EMAIL
}

data class ViewerDetectedEntity(
    val type: ViewerEntityType,
    val displayValue: String,
    val actionValue: String
)

private val VIEWER_IBAN_REGEX = Regex("""\b[Tt][Rr]\d{2}(?:[\s-]?[0-9A-Za-z]){22}\b""")
private val VIEWER_EMAIL_REGEX = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
private val VIEWER_URL_REGEX = Regex("""(?:https?://|www\.)[^\s<>()\[\]{}"']+""", RegexOption.IGNORE_CASE)
private val VIEWER_PHONE_REGEX = Regex("""(?<!\w)(?:\+?\d{1,3}[\s.-]?)?(?:\(?\d{3}\)?[\s.-]?)\d{3}[\s.-]?\d{2,4}(?:[\s.-]?\d{2,4})?(?!\w)""")

/**
 * Extracts actionable entities (IBAN, phone numbers, URLs, emails) from selected or page OCR text.
 */
fun extractViewerEntities(text: String, maxEntities: Int = 6): List<ViewerDetectedEntity> {
    if (text.isBlank()) return emptyList()
    val results = mutableListOf<ViewerDetectedEntity>()
    val seenKeys = mutableSetOf<String>()
    val occupiedSpans = mutableListOf<IntRange>()

    fun overlapsOccupied(range: IntRange): Boolean =
        occupiedSpans.any { existing -> range.first <= existing.last && range.last >= existing.first }

    fun addIfUnique(entity: ViewerDetectedEntity, span: IntRange) {
        val dedupeKey = "${entity.type.name}:${entity.actionValue.lowercase(Locale.ROOT)}"
        if (seenKeys.add(dedupeKey) && results.size < maxEntities) {
            results.add(entity)
            occupiedSpans.add(span)
        }
    }

    // 1. IBAN (Turkish TR + 24 alphanumeric chars)
    VIEWER_IBAN_REGEX.findAll(text).forEach { match ->
        val compact = match.value.replace(Regex("""[\s-]"""), "").uppercase(Locale.ROOT)
        if (compact.length == 26 && compact.startsWith("TR")) {
            val masked = "TR•• ${compact.takeLast(4)}"
            addIfUnique(
                ViewerDetectedEntity(
                    type = ViewerEntityType.IBAN,
                    displayValue = masked,
                    actionValue = compact
                ),
                match.range
            )
        }
    }

    // 2. Email addresses
    VIEWER_EMAIL_REGEX.findAll(text).forEach { match ->
        if (!overlapsOccupied(match.range)) {
            val email = match.value.trim()
            addIfUnique(
                ViewerDetectedEntity(
                    type = ViewerEntityType.EMAIL,
                    displayValue = email,
                    actionValue = email
                ),
                match.range
            )
        }
    }

    // 3. URLs
    VIEWER_URL_REGEX.findAll(text).forEach { match ->
        if (!overlapsOccupied(match.range)) {
            val cleaned = match.value.trimEnd('.', ',', ';', ':', ')', ']', '!', '?')
            if (cleaned.length >= 6) {
                val url = if (cleaned.startsWith("http://", ignoreCase = true) ||
                    cleaned.startsWith("https://", ignoreCase = true)
                ) {
                    cleaned
                } else {
                    "https://$cleaned"
                }
                addIfUnique(
                    ViewerDetectedEntity(
                        type = ViewerEntityType.URL,
                        displayValue = cleaned.removePrefix("https://").removePrefix("http://"),
                        actionValue = url
                    ),
                    match.range
                )
            }
        }
    }

    // 4. Phone numbers (10-15 digits, skipping overlaps with IBAN/URL/email)
    VIEWER_PHONE_REGEX.findAll(text).forEach { match ->
        if (!overlapsOccupied(match.range)) {
            val raw = match.value.trim()
            val digits = raw.filter { it.isDigit() }
            if (digits.length in 10..15) {
                val dialTarget = if (raw.startsWith("+")) "+$digits" else digits
                addIfUnique(
                    ViewerDetectedEntity(
                        type = ViewerEntityType.PHONE,
                        displayValue = raw,
                        actionValue = dialTarget
                    ),
                    match.range
                )
            }
        }
    }

    return results
}

/**
 * Builds an inclusive reading-order index set between [anchorIndex] and [targetIndex].
 */
fun computeLineSelectionRange(anchorIndex: Int, targetIndex: Int): Set<Int> {
    val start = min(anchorIndex, targetIndex)
    val end = max(anchorIndex, targetIndex)
    return (start..end).toSet()
}

/**
 * Joins selected lines in reading order, separating same-row columns by a space and distinct rows by newline.
 */
fun formatSelectedLinesForCopy(
    lines: List<ViewerSelectableLine>,
    selectedIndices: Set<Int>
): String {
    if (lines.isEmpty() || selectedIndices.isEmpty()) return ""
    val selected = lines
        .filter { it.index in selectedIndices && it.text.isNotBlank() }
        .sortedBy { it.index }
    if (selected.isEmpty()) return ""

    val out = StringBuilder()
    var prev: ViewerSelectableLine? = null
    for (line in selected) {
        if (prev != null) {
            val rowTol = max(prev.height, line.height) * 0.55f
            val sameRow = abs(prev.centerY - line.centerY) <= rowTol && line.left >= prev.left
            out.append(if (sameRow) " " else "\n")
        }
        out.append(line.text)
        prev = line
    }
    return out.toString().trim()
}

/**
 * Extracts ML Kit positioned OCR lines from a resolved file path off the main thread.
 */
suspend fun extractViewerSelectableLayerFromPath(
    context: Context,
    resolvedPath: String,
    maxBitmapDim: Int = 1600
): ViewerOcrExtractionResult = withContext(Dispatchers.IO) {
    val bmp = DocumentImageProcessor.loadBitmapFromFile(resolvedPath, maxBitmapDim)
        ?: return@withContext ViewerOcrExtractionResult()
    val w = bmp.width
    val h = bmp.height
    try {
        val layer = OnDeviceOcrEngine.extractSearchablePageLayer(bmp, context)
        ViewerOcrExtractionResult(
            layer = layer,
            imageWidth = w,
            imageHeight = h
        )
    } finally {
        if (!bmp.isRecycled) bmp.recycle()
    }
}

/**
 * Renders interactive ML Kit text-line highlights (and optional passive OCR search match boxes)
 * directly on top of a scanned document page.
 */
@Composable
fun ViewerSelectableTextOverlay(
    lines: List<ViewerSelectableLine>,
    selectedLineIndices: Set<Int>,
    enabled: Boolean,
    imageWidth: Int,
    imageHeight: Int,
    useFitBounds: Boolean,
    onToggleLine: (Int) -> Unit,
    onSelectRange: (Set<Int>) -> Unit,
    modifier: Modifier = Modifier,
    searchMatchedLineIndices: Set<Int> = emptySet(),
    searchHighlightColor: Color = FavoriteGold,
    accentColor: Color = ScannerLaserCyan,
    testTagPrefix: String = "viewer_selectable_text"
) {
    val hasSearchMatches = searchMatchedLineIndices.isNotEmpty()
    if ((!enabled && !hasSearchMatches) || lines.isEmpty()) return

    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val latestLines by rememberUpdatedState(lines)
    val latestOnToggleLine by rememberUpdatedState(onToggleLine)
    val latestOnSelectRange by rememberUpdatedState(onSelectRange)

    fun toNormalizedImagePoint(offset: Offset): Pair<Float, Float>? {
        val rect = if (useFitBounds) {
            computeFittedContentRect(
                containerWidth = boxSize.width.toFloat(),
                containerHeight = boxSize.height.toFloat(),
                imageWidth = imageWidth.toFloat(),
                imageHeight = imageHeight.toFloat()
            )
        } else {
            NormalizedContentRect(
                left = 0f,
                top = 0f,
                width = boxSize.width.toFloat(),
                height = boxSize.height.toFloat()
            )
        }
        if (rect.width <= 1f || rect.height <= 1f) return null
        val nx = (offset.x - rect.left) / rect.width
        val ny = (offset.y - rect.top) / rect.height
        if (nx !in -0.05f..1.05f || ny !in -0.05f..1.05f) return null
        return nx.coerceIn(0f, 1f) to ny.coerceIn(0f, 1f)
    }

    var dragAnchorIndex by remember { mutableStateOf<Int?>(null) }

    val gestureModifier = if (enabled) {
        Modifier
            .pointerInput(lines, imageWidth, imageHeight, useFitBounds) {
                detectTapGestures { offset ->
                    val (nx, ny) = toNormalizedImagePoint(offset) ?: return@detectTapGestures
                    val hitIdx = findLineIndexAtNormalizedPoint(latestLines, nx, ny)
                    if (hitIdx != null) {
                        latestOnToggleLine(hitIdx)
                    }
                }
            }
            .pointerInput(lines, imageWidth, imageHeight, useFitBounds) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val (nx, ny) = toNormalizedImagePoint(startOffset) ?: return@detectDragGestures
                        val startIdx = findLineIndexAtNormalizedPoint(latestLines, nx, ny, hitPadding = 0.024f)
                        dragAnchorIndex = startIdx
                        if (startIdx != null) {
                            latestOnSelectRange(setOf(startIdx))
                        }
                    },
                    onDrag = { change, _ ->
                        val anchor = dragAnchorIndex ?: return@detectDragGestures
                        change.consume()
                        val (nx, ny) = toNormalizedImagePoint(change.position) ?: return@detectDragGestures
                        val curIdx = findLineIndexAtNormalizedPoint(latestLines, nx, ny, hitPadding = 0.03f)
                            ?: return@detectDragGestures
                        latestOnSelectRange(computeLineSelectionRange(anchor, curIdx))
                    },
                    onDragEnd = { dragAnchorIndex = null },
                    onDragCancel = { dragAnchorIndex = null }
                )
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
            .then(gestureModifier)
            .testTag("${testTagPrefix}_overlay")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rect = if (useFitBounds) {
                computeFittedContentRect(
                    containerWidth = size.width,
                    containerHeight = size.height,
                    imageWidth = imageWidth.toFloat(),
                    imageHeight = imageHeight.toFloat()
                )
            } else {
                NormalizedContentRect(0f, 0f, size.width, size.height)
            }
            if (rect.width <= 1f || rect.height <= 1f) return@Canvas

            val padPx = 2.dp.toPx()
            val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            val strokeUnselected = Stroke(width = 1.dp.toPx())
            val strokeSelected = Stroke(width = 1.8.dp.toPx())

            lines.forEach { line ->
                val isSelected = enabled && line.index in selectedLineIndices
                val isSearchMatch = line.index in searchMatchedLineIndices
                if (!enabled && !isSearchMatch) return@forEach

                val l = (rect.left + line.left * rect.width - padPx).coerceAtLeast(rect.left)
                val t = (rect.top + line.top * rect.height - padPx).coerceAtLeast(rect.top)
                val r = (rect.left + line.right * rect.width + padPx).coerceAtMost(rect.left + rect.width)
                val b = (rect.top + line.bottom * rect.height + padPx).coerceAtMost(rect.top + rect.height)
                val boxW = (r - l).coerceAtLeast(4f)
                val boxH = (b - t).coerceAtLeast(4f)

                val fillColor = when {
                    isSelected -> accentColor.copy(alpha = 0.34f)
                    isSearchMatch -> searchHighlightColor.copy(alpha = 0.32f)
                    else -> accentColor.copy(alpha = 0.10f)
                }
                val borderColor = when {
                    isSelected -> accentColor
                    isSearchMatch -> searchHighlightColor
                    else -> accentColor.copy(alpha = 0.45f)
                }
                val borderStroke = if (isSelected || isSearchMatch) strokeSelected else strokeUnselected

                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(l, t),
                    size = Size(boxW, boxH),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(l, t),
                    size = Size(boxW, boxH),
                    cornerRadius = radius,
                    style = borderStroke
                )
            }
        }
    }
}

/**
 * Floating Material 3 action bar displayed inside the viewer when ML Kit text selection is active,
 * featuring smart 1-tap chips for detected IBAN, phone, URL, and email entities.
 */
@Composable
fun ViewerTextSelectionActionBar(
    visible: Boolean,
    isExtracting: Boolean,
    totalLineCount: Int,
    selectedLineCount: Int,
    onCopySelected: () -> Unit,
    onSelectAll: () -> Unit,
    onClearOrClose: () -> Unit,
    modifier: Modifier = Modifier,
    detectedEntities: List<ViewerDetectedEntity> = emptyList(),
    darkHud: Boolean = true,
    testTagPrefix: String = "viewer_text_select"
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        val bg = if (darkHud) ScannerHudSurface.copy(alpha = 0.94f) else MaterialTheme.colorScheme.surfaceContainerHigh
        val fg = if (darkHud) Color.White else MaterialTheme.colorScheme.onSurface
        val border = if (darkHud) ScannerLaserCyan.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        val accent = if (darkHud) ScannerLaserCyan else MaterialTheme.colorScheme.primary
        val entityAccent = if (darkHud) AmberHighlightDark else AmberHighlightLight

        Surface(
            color = bg,
            border = BorderStroke(1.dp, border),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 6.dp,
            modifier = Modifier.testTag("${testTagPrefix}_bar")
        ) {
            Column(modifier = Modifier.padding(bottom = if (detectedEntities.isNotEmpty()) 6.dp else 0.dp)) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isExtracting) {
                        CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.TextFields,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = when {
                            isExtracting -> "Metin taranıyor…"
                            totalLineCount == 0 -> "Metin algılanamadı"
                            selectedLineCount == 0 -> "Metne dokunun/sürükleyin ($totalLineCount)"
                            else -> "$selectedLineCount satır seçildi"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = fg,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (totalLineCount > 0 && selectedLineCount < totalLineCount) {
                        TextButton(
                            onClick = onSelectAll,
                            modifier = Modifier.testTag("${testTagPrefix}_select_all")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelectAll,
                                contentDescription = "Tüm metni seç",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Tümü",
                                color = accent,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (selectedLineCount > 0) {
                        Button(
                            onClick = onCopySelected,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = if (darkHud) OnOpticalTealDark else MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("${testTagPrefix}_copy")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Seçili metni kopyala",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Kopyala",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onClearOrClose,
                        modifier = Modifier.testTag("${testTagPrefix}_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (selectedLineCount > 0) "Seçimi temizle" else "Metin seçimini kapat",
                            tint = fg.copy(alpha = 0.85f)
                        )
                    }
                }

                if (detectedEntities.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        detectedEntities.forEachIndexed { idx, entity ->
                            val (icon, chipLabel) = when (entity.type) {
                                ViewerEntityType.IBAN -> Icons.Rounded.AccountBalance to "IBAN Kopyala • ${entity.displayValue}"
                                ViewerEntityType.PHONE -> Icons.Rounded.Call to "Ara • ${entity.displayValue}"
                                ViewerEntityType.URL -> Icons.AutoMirrored.Rounded.OpenInNew to "Aç • ${entity.displayValue.take(22)}"
                                ViewerEntityType.EMAIL -> Icons.Rounded.Email to "E-posta • ${entity.displayValue.take(22)}"
                            }
                            AssistChip(
                                onClick = {
                                    when (entity.type) {
                                        ViewerEntityType.IBAN -> {
                                            scope.launch {
                                                safeCopyPlainText(
                                                    context = context,
                                                    clipboard = clipboard,
                                                    label = "IBAN",
                                                    text = entity.actionValue,
                                                    source = "Akıllı Varlık Kopyalama",
                                                    onSuccess = {
                                                        Toast.makeText(context, "IBAN panoya kopyalandı", Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        }
                                        ViewerEntityType.PHONE -> {
                                            val launched = runCatching {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(entity.actionValue)}"))
                                                context.startActivity(intent)
                                            }.isSuccess
                                            if (!launched) {
                                                Toast.makeText(context, "Arama uygulaması açılamadı", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        ViewerEntityType.URL -> {
                                            val launched = runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(entity.actionValue))
                                                context.startActivity(intent)
                                            }.isSuccess
                                            if (!launched) {
                                                Toast.makeText(context, "Bağlantı açılamadı", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        ViewerEntityType.EMAIL -> {
                                            val launched = runCatching {
                                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(entity.actionValue)}"))
                                                context.startActivity(intent)
                                            }.isSuccess
                                            if (!launched) {
                                                Toast.makeText(context, "E-posta uygulaması açılamadı", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = entityAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        maxLines = 1
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (darkHud) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (darkHud) entityAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("${testTagPrefix}_entity_$idx")
                            )
                        }
                    }
                }
            }
        }
    }
}
