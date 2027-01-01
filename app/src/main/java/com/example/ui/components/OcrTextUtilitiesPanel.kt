package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import java.util.Locale

enum class OcrQuickEntityType(val label: String, val icon: ImageVector) {
    IBAN("IBAN", Icons.Rounded.AccountBalance),
    EMAIL("E-posta", Icons.Rounded.Email),
    PHONE("Telefon", Icons.Rounded.Phone),
    DATE("Tarih", Icons.Rounded.CalendarToday),
    AMOUNT("Tutar", Icons.Rounded.Payments)
}

data class OcrQuickEntity(
    val type: OcrQuickEntityType,
    val value: String
)

private val HYPHEN_WRAP_REGEX = Regex("([\\p{L}])-\\s*\\n\\s*([\\p{L}])")
private val MULTI_SPACE_REGEX = Regex("[ \\t\\x0B\\f\\r]{2,}")
private val LIST_LINE_PREFIX_REGEX = Regex("^(\\s*([-*•]|\\d+[.)])\\s+)")

/**
 * Pure JVM-testable OCR cleanup helper:
 * - Normalizes CRLF to LF
 * - Rejoins words split across lines with trailing hyphens (e.g. "söz-\nleşme" -> "sözleşme")
 * - Optionally unwraps single broken line breaks inside paragraphs while preserving blank lines and list items
 * - Collapses duplicate spaces and trims each line
 */
fun cleanOcrTextFormatting(
    text: String,
    unwrapParagraphs: Boolean = true
): String {
    if (text.isBlank()) return ""
    var normalized = text
        .replace("\r\n", "\n")
        .replace('\r', '\n')
    normalized = HYPHEN_WRAP_REGEX.replace(normalized) { m -> "${m.groupValues[1]}${m.groupValues[2]}" }

    val rawLines = normalized.split('\n').map { line ->
        MULTI_SPACE_REGEX.replace(line, " ").trim()
    }

    if (!unwrapParagraphs) {
        return rawLines
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    val result = StringBuilder()
    var prevWasBlank = true
    var prevLine = ""
    for (line in rawLines) {
        if (line.isEmpty()) {
            if (!prevWasBlank && result.isNotEmpty()) {
                result.append("\n\n")
            }
            prevWasBlank = true
            prevLine = ""
            continue
        }
        val isListLine = LIST_LINE_PREFIX_REGEX.containsMatchIn(line)
        val shouldStartNewLine = prevWasBlank ||
            isListLine ||
            prevLine.endsWith(":") ||
            prevLine.endsWith(".") ||
            prevLine.endsWith("!") ||
            prevLine.endsWith("?")
        if (result.isNotEmpty() && !prevWasBlank) {
            result.append(if (shouldStartNewLine) "\n" else " ")
        }
        result.append(line)
        prevWasBlank = false
        prevLine = line
    }
    return result.toString().trim()
}

/**
 * Pure JVM-testable Turkish-aware Find & Replace helper for OCR text editing.
 * Returns the updated text and total number of occurrences replaced.
 */
fun replaceOcrOccurrences(
    text: String,
    find: String,
    replacement: String,
    ignoreCase: Boolean = true
): Pair<String, Int> {
    if (text.isEmpty() || find.isEmpty()) return text to 0
    val trLocale = Locale.forLanguageTag("tr-TR")
    val haystack = if (ignoreCase) text.lowercase(trLocale) else text
    val needle = if (ignoreCase) find.lowercase(trLocale) else find
    if (needle.isEmpty()) return text to 0

    // Guard against length mismatch from special Unicode lowercase expansion by mapping directly when safe
    if (haystack.length != text.length) {
        val regex = Regex(Regex.escape(find), if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet())
        val matches = regex.findAll(text).count()
        return if (matches == 0) text to 0 else regex.replace(text, Regex.escapeReplacement(replacement)) to matches
    }

    val sb = StringBuilder(text.length)
    var searchStart = 0
    var count = 0
    while (searchStart <= haystack.length) {
        val idx = haystack.indexOf(needle, startIndex = searchStart)
        if (idx < 0) {
            sb.append(text, searchStart, text.length)
            break
        }
        sb.append(text, searchStart, idx)
        sb.append(replacement)
        searchStart = idx + needle.length
        count++
    }
    return sb.toString() to count
}

private val TR_IBAN_REGEX = Regex("\\bTR\\s?\\d{2}(?:\\s?\\d{4}){5}\\s?\\d{2}\\b", RegexOption.IGNORE_CASE)
private val EMAIL_REGEX = Regex("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b")
private val PHONE_REGEX = Regex("(?:\\+90\\s?|0)\\s?\\(?[2-5]\\d{2}\\)?[\\s.-]?\\d{3}[\\s.-]?\\d{2}[\\s.-]?\\d{2}")
private val DATE_REGEX = Regex("\\b(?:0?[1-9]|[12]\\d|3[01])[./-](?:0?[1-9]|1[0-2])[./-](?:19|20)\\d{2}\\b")
private val AMOUNT_REGEX = Regex("\\b\\d{1,3}(?:[.,]\\d{3})*(?:[.,]\\d{2})\\s?(?:TL|TRY|USD|EUR|₺|\\$|€)\\b", RegexOption.IGNORE_CASE)

/**
 * Extracts unique, one-tap-copyable structured entities (IBAN, Email, Phone, Date, Amount)
 * directly from OCR text without network calls.
 */
fun extractOcrQuickEntities(
    text: String,
    maxPerType: Int = 2
): List<OcrQuickEntity> {
    if (text.isBlank() || maxPerType <= 0) return emptyList()
    val results = mutableListOf<OcrQuickEntity>()
    fun collect(type: OcrQuickEntityType, regex: Regex, normalizer: (String) -> String = { it.trim() }) {
        val seen = mutableSetOf<String>()
        for (match in regex.findAll(text)) {
            val cleaned = normalizer(match.value)
            val key = cleaned.lowercase(Locale.ROOT)
            if (cleaned.isNotEmpty() && seen.add(key)) {
                results.add(OcrQuickEntity(type = type, value = cleaned))
                if (seen.size >= maxPerType) break
            }
        }
    }
    collect(OcrQuickEntityType.IBAN, TR_IBAN_REGEX) { it.replace(Regex("\\s+"), "").uppercase(Locale.ROOT) }
    collect(OcrQuickEntityType.EMAIL, EMAIL_REGEX)
    collect(OcrQuickEntityType.PHONE, PHONE_REGEX) { it.replace(Regex("\\s+"), " ").trim() }
    collect(OcrQuickEntityType.DATE, DATE_REGEX)
    collect(OcrQuickEntityType.AMOUNT, AMOUNT_REGEX) { it.replace(Regex("\\s+"), " ").trim() }
    return results
}

/**
 * Compact OCR power utilities strip:
 * - One-tap text cleanup (unwrap broken lines & trim spaces) with Undo
 * - Expandable Turkish-aware Find & Replace bar
 * - One-tap copy chips for extracted IBAN, Email, Phone, Date, and Amount values
 */
@Composable
fun OcrTextUtilitiesStrip(
    text: String,
    enabled: Boolean,
    canUndoLocalEdit: Boolean,
    onApplyCleanedText: (String) -> Unit,
    onReplaceAll: (updatedText: String, replacedCount: Int) -> Unit,
    onReplaceFirst: ((updatedText: String) -> Unit)? = null,
    onUndoLocalEdit: () -> Unit,
    onCopyEntity: (OcrQuickEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var ignoreCase by remember { mutableStateOf(true) }

    val quickEntities = remember(text) { extractOcrQuickEntities(text, maxPerType = 2) }
    val matchCount = remember(text, findQuery, ignoreCase) {
        if (findQuery.isEmpty()) 0 else replaceOcrOccurrences(text, findQuery, findQuery, ignoreCase).second
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "ocr_util_cleanup") {
                Surface(
                    onClick = {
                        val cleaned = cleanOcrTextFormatting(text, unwrapParagraphs = true)
                        if (cleaned != text) onApplyCleanedText(cleaned)
                    },
                    enabled = enabled && text.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ocr_cleanup_lines_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = "Satırları ve boşlukları temizle",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Satırları Düzenle",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
            item(key = "ocr_util_find_replace") {
                FilterChip(
                    selected = showFindReplace,
                    enabled = enabled && text.isNotBlank(),
                    onClick = { showFindReplace = !showFindReplace },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.FindReplace,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Bul & Değiştir",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("ocr_find_replace_toggle")
                )
            }
            if (canUndoLocalEdit) {
                item(key = "ocr_util_undo_local") {
                    Surface(
                        onClick = onUndoLocalEdit,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ocr_util_undo_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Son metin değişikliğini geri al",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Geri Al",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
            items(quickEntities, key = { "${it.type.name}_${it.value}" }) { entity ->
                Surface(
                    onClick = { onCopyEntity(entity) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ocr_quick_entity_${entity.type.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = entity.type.icon,
                            contentDescription = entity.type.label,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${entity.type.label}: ${entity.value}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Kopyala",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showFindReplace,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ocr_find_replace_panel")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (findQuery.isEmpty()) "Bul & Değiştir" else "$matchCount eşleşme bulundu",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = {
                                showFindReplace = false
                                findQuery = ""
                                replaceQuery = ""
                            },
                            modifier = Modifier.testTag("ocr_find_replace_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kapat", modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { findQuery = it },
                            label = { Text("Bul") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ocr_find_input")
                        )
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            label = { Text("Değiştir") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ocr_replace_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { ignoreCase = !ignoreCase },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ocr_find_case_toggle")
                        ) {
                            Text(
                                text = if (ignoreCase) "Harf duyarsız" else "Harf duyarlı",
                                maxLines = 1
                            )
                        }
                        if (onReplaceFirst != null) {
                            OutlinedButton(
                                onClick = {
                                    val (updated, replaced) = replaceFirstOcrOccurrence(text, findQuery, replaceQuery, ignoreCase)
                                    if (replaced) onReplaceFirst(updated)
                                },
                                enabled = findQuery.isNotEmpty() && matchCount > 0,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("ocr_replace_first_button")
                            ) {
                                Text("İlkini Değiştir")
                            }
                        }
                        Button(
                            onClick = {
                                val (updated, count) = replaceOcrOccurrences(text, findQuery, replaceQuery, ignoreCase)
                                if (count > 0) {
                                    onReplaceAll(updated, count)
                                }
                            },
                            enabled = findQuery.isNotEmpty() && matchCount > 0,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("ocr_replace_all_button")
                        ) {
                            Text("Tümü ($matchCount)")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pinch-to-zoom and double-tap preview pane extracted from OcrResultScreen.
 */
@Composable
fun ZoomableOcrPreviewPane(
    imagePath: String,
    modifier: Modifier = Modifier
) {
    var scale by remember(imagePath) { mutableFloatStateOf(1f) }
    var offsetX by remember(imagePath) { mutableFloatStateOf(0f) }
    var offsetY by remember(imagePath) { mutableFloatStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffsets(targetScale: Float, rawX: Float, rawY: Float): Pair<Float, Float> {
        if (targetScale <= 1.01f || containerSize.width == 0 || containerSize.height == 0) {
            return 0f to 0f
        }
        val maxX = (containerSize.width * (targetScale - 1f)) / 2f
        val maxY = (containerSize.height * (targetScale - 1f)) / 2f
        return rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(-maxY, maxY)
    }

    val isZoomed = scale > 1.05f || offsetX != 0f || offsetY != 0f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .testTag("ocr_split_image_pane")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { containerSize = it }
                .pointerInput(imagePath) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.05f) {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                scale = 2.2f
                            }
                        }
                    )
                }
                .pointerInput(imagePath) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        val (cx, cy) = clampOffsets(nextScale, offsetX + pan.x, offsetY + pan.y)
                        scale = nextScale
                        offsetX = cx
                        offsetY = cy
                    }
                }
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = "Kaynak belge görseli",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isZoomed) "%${(scale * 100).toInt()}" else "Kaynak Görsel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }
            }

            if (isZoomed) {
                IconButton(
                    onClick = {
                        scale = 1f
                        offsetX = 0f
                        offsetY = 0f
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .testTag("ocr_preview_reset_zoom")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Yakınlaştırmayı sıfırla",
                            tint = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
