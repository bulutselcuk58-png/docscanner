package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SignatureInputMode(val label: String) {
    DRAW("Çiz"),
    TYPED("Yazılı İmza")
}

enum class TypedSignatureStyle(
    val label: String,
    val skewX: Float,
    val letterSpacingEm: Float,
    val isBold: Boolean
) {
    CLASSIC_ITALIC("Klasik İtalik", skewX = -0.26f, letterSpacingEm = 0.02f, isBold = false),
    ELEGANT_THIN("Zarif İnce", skewX = -0.18f, letterSpacingEm = 0.08f, isBold = false),
    MODERN_BOLD("Modern Kalın", skewX = -0.12f, letterSpacingEm = 0.01f, isBold = true)
}

data class SignatureStroke(
    val points: List<Offset>,
    val colorArgb: Int,
    val widthPx: Float
)

data class SignatureHistoryState(
    val strokes: List<SignatureStroke> = emptyList(),
    val redoStack: List<SignatureStroke> = emptyList(),
    val maxHistory: Int = 50
) {
    val canUndo: Boolean get() = strokes.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
}

/**
 * Pure-Kotlin quadratic curve segment for silky-smooth rendering on both Compose Canvas and Android Canvas.
 */
data class SmoothCurveSegment(
    val controlX: Float,
    val controlY: Float,
    val endX: Float,
    val endY: Float
)

/**
 * Converts raw pointer samples into smooth quadratic Bézier midpoint segments to eliminate jagged lines.
 */
fun computeSmoothQuadraticSegments(points: List<Offset>): List<SmoothCurveSegment> {
    if (points.size < 2) return emptyList()
    if (points.size == 2) {
        return listOf(
            SmoothCurveSegment(
                controlX = (points[0].x + points[1].x) * 0.5f,
                controlY = (points[0].y + points[1].y) * 0.5f,
                endX = points[1].x,
                endY = points[1].y
            )
        )
    }
    val segments = ArrayList<SmoothCurveSegment>(points.size - 1)
    for (i in 1 until points.size - 1) {
        val curr = points[i]
        val next = points[i + 1]
        segments.add(
            SmoothCurveSegment(
                controlX = curr.x,
                controlY = curr.y,
                endX = (curr.x + next.x) * 0.5f,
                endY = (curr.y + next.y) * 0.5f
            )
        )
    }
    val last = points.last()
    val prev = points[points.lastIndex - 1]
    segments.add(
        SmoothCurveSegment(
            controlX = prev.x,
            controlY = prev.y,
            endX = last.x,
            endY = last.y
        )
    )
    return segments
}

fun pushSignatureStroke(
    state: SignatureHistoryState,
    stroke: SignatureStroke
): SignatureHistoryState {
    if (stroke.points.size < 2) return state
    val next = (state.strokes + stroke).takeLast(state.maxHistory.coerceAtLeast(1))
    return state.copy(strokes = next, redoStack = emptyList())
}

fun undoSignatureStroke(state: SignatureHistoryState): SignatureHistoryState {
    if (state.strokes.isEmpty()) return state
    val removed = state.strokes.last()
    return state.copy(
        strokes = state.strokes.dropLast(1),
        redoStack = (listOf(removed) + state.redoStack).take(state.maxHistory.coerceAtLeast(1))
    )
}

fun redoSignatureStroke(state: SignatureHistoryState): SignatureHistoryState {
    if (state.redoStack.isEmpty()) return state
    val restored = state.redoStack.first()
    return state.copy(
        strokes = (state.strokes + restored).takeLast(state.maxHistory.coerceAtLeast(1)),
        redoStack = state.redoStack.drop(1)
    )
}

/**
 * Generates quick initials (e.g., "Ahmet Yılmaz" -> "A.Y.") for paraf / monogram stamps.
 */
fun buildInitialsFromName(name: String): String {
    val parts = name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
    if (parts.isEmpty()) return "A.Y."
    val locale = Locale.forLanguageTag("tr-TR")
    return parts.take(3).joinToString(".") { it.first().uppercase(locale) } + "."
}

/**
 * Formats a concise Turkish date string used for quick signature date stamps.
 */
fun formatTurkishStampDate(timestampMs: Long = System.currentTimeMillis()): String {
    return SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date(timestampMs))
}

/**
 * Formats a typed signature label with optional date suffix.
 */
fun buildSignaturePresetLabel(rawName: String, includeDate: Boolean, nowMs: Long = System.currentTimeMillis()): String {
    val base = rawName.trim().ifBlank { "İmzam" }
    return if (includeDate) "$base • ${formatTurkishStampDate(nowMs)}" else base
}

/**
 * Summarizes brush presets for Page Annotation tools.
 */
data class BrushPreset(
    val label: String,
    val widthFraction: Float
)

val PEN_BRUSH_PRESETS = listOf(
    BrushPreset("İnce", 0.0048f),
    BrushPreset("Orta", 0.0085f),
    BrushPreset("Kalın", 0.0155f)
)

val HIGHLIGHTER_BRUSH_PRESETS = listOf(
    BrushPreset("İnce", 0.025f),
    BrushPreset("Orta", 0.044f),
    BrushPreset("Geniş", 0.068f)
)

/**
 * Computes a concise selection summary string for the Files batch bar (doc count, page count, distinct tags).
 */
fun formatFilesBatchSummary(
    selectedDocCount: Int,
    totalPageCount: Int,
    distinctTagCount: Int
): String {
    val parts = mutableListOf("$selectedDocCount belge", "$totalPageCount sayfa")
    if (distinctTagCount > 0) {
        parts.add("$distinctTagCount etiket")
    }
    return parts.joinToString(" • ")
}
