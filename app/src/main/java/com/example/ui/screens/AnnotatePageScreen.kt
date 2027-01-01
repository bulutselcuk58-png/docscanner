package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.NormPoint
import com.example.scanner.NormalizedRectBox
import com.example.scanner.NormalizedStroke
import com.example.scanner.NormalizedTextStamp
import com.example.ui.components.AnnotateQuickStampsBar
import com.example.ui.components.HIGHLIGHTER_BRUSH_PRESETS
import com.example.ui.components.PEN_BRUSH_PRESETS
import com.example.ui.components.clampAnnotationPanOffset
import com.example.ui.components.clampAnnotationZoom
import com.example.ui.components.computeSmoothQuadraticSegments
import com.example.ui.components.computeStaggeredStampPosition
import com.example.ui.components.computeStraightLineLengthFraction
import com.example.ui.components.snapLineEndPoint
import com.example.ui.theme.ErrorContainerDark
import com.example.ui.theme.HighlightCyanSwatch
import com.example.ui.theme.HighlightGreenSwatch
import com.example.ui.theme.HighlightPinkSwatch
import com.example.ui.theme.HighlightYellowSwatch
import com.example.ui.theme.InkBlackSwatch
import com.example.ui.theme.InkBlueSwatch
import com.example.ui.theme.InkRedSwatch
import com.example.ui.theme.InkTealSwatch
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerWarningAmber
import com.example.ui.theme.StudioBackgroundDark
import com.example.ui.theme.StudioSurfaceDark
import com.example.viewmodel.AnnotationPageState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class AnnotationTool(val label: String, val icon: ImageVector) {
    HIGHLIGHT("Fosforlu", Icons.Rounded.BorderColor),
    PEN("Kalem", Icons.Rounded.Edit),
    LINE("Çizgi", Icons.Rounded.HorizontalRule),
    REDACT("Sansür", Icons.Rounded.Block),
    NOTE("Not", Icons.AutoMirrored.Rounded.NoteAdd)
}

private sealed interface AnnotationAction {
    data class AddStroke(val stroke: NormalizedStroke) : AnnotationAction
    data class AddRedaction(val box: NormalizedRectBox) : AnnotationAction
    data class AddText(val note: NormalizedTextStamp) : AnnotationAction
}

@Composable
fun AnnotatePageScreen(
    state: AnnotationPageState?,
    onApply: (List<NormalizedStroke>, List<NormalizedRectBox>, List<NormalizedTextStamp>) -> Unit,
    onScanPii: () -> Unit = {},
    onTogglePiiItem: (String) -> Unit = {},
    onDismissPiiError: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    if (state == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioBackgroundDark),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ScannerLaserCyan)
        }
        return
    }

    var pageBitmap by remember(state.readableImagePath) { mutableStateOf<Bitmap?>(null) }
    var activeTool by remember(state.page.id, state.autoScanPiiOnOpen) {
        mutableStateOf(if (state.autoScanPiiOnOpen) AnnotationTool.REDACT else AnnotationTool.HIGHLIGHT)
    }
    var showNoteDialog by remember { mutableStateOf(false) }

    val penColors = listOf(InkRedSwatch, InkBlueSwatch, InkBlackSwatch, InkTealSwatch)
    val highlightColors = listOf(HighlightYellowSwatch, HighlightGreenSwatch, HighlightCyanSwatch, HighlightPinkSwatch)

    var selectedPenColor by remember { mutableStateOf(penColors.first()) }
    var selectedHighlightColor by remember { mutableStateOf(highlightColors.first()) }
    var penWidthFraction by remember { mutableFloatStateOf(0.0085f) }
    var highlightWidthFraction by remember { mutableFloatStateOf(0.044f) }
    var highlightOpacity by remember { mutableFloatStateOf(0.37f) }
    var lineSnap45 by remember { mutableStateOf(true) }
    var isZoomInspectMode by remember { mutableStateOf(false) }
    var zoomScale by remember(state.page.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(state.page.id) { mutableStateOf(Offset.Zero) }

    val strokes = remember(state.page.id) { mutableStateListOf<NormalizedStroke>() }
    val redactions = remember(state.page.id) { mutableStateListOf<NormalizedRectBox>() }
    val textNotes = remember(state.page.id) { mutableStateListOf<NormalizedTextStamp>() }
    val undoStack = remember(state.page.id) { mutableStateListOf<AnnotationAction>() }
    val redoStack = remember(state.page.id) { mutableStateListOf<AnnotationAction>() }

    // Live drag preview state
    val activeStrokePoints = remember { mutableStateListOf<NormPoint>() }
    var dragRectStart by remember { mutableStateOf<NormPoint?>(null) }
    var dragRectEnd by remember { mutableStateOf<NormPoint?>(null) }
    var dragLineStart by remember { mutableStateOf<NormPoint?>(null) }
    var dragLineEnd by remember { mutableStateOf<NormPoint?>(null) }

    LaunchedEffect(state.readableImagePath) {
        pageBitmap = withContext(Dispatchers.IO) {
            DocumentImageProcessor.loadBitmapFromFile(state.readableImagePath, 1600)
        }
    }

    fun undoLast() {
        val last = undoStack.removeLastOrNull() ?: return
        redoStack.add(last)
        when (last) {
            is AnnotationAction.AddStroke -> strokes.remove(last.stroke)
            is AnnotationAction.AddRedaction -> redactions.remove(last.box)
            is AnnotationAction.AddText -> textNotes.removeAll { it.id == last.note.id }
        }
    }

    fun redoLast() {
        val item = redoStack.removeLastOrNull() ?: return
        undoStack.add(item)
        when (item) {
            is AnnotationAction.AddStroke -> strokes.add(item.stroke)
            is AnnotationAction.AddRedaction -> redactions.add(item.box)
            is AnnotationAction.AddText -> textNotes.add(item.note)
        }
    }

    fun clearAll() {
        strokes.clear()
        redactions.clear()
        textNotes.clear()
        undoStack.clear()
        redoStack.clear()
    }

    val selectedAiPiiBoxes = state.detectedPiiItems.filter { it.isSelected }
    val hasAnyChanges = strokes.isNotEmpty() || redactions.isNotEmpty() || textNotes.isNotEmpty() || selectedAiPiiBoxes.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBackgroundDark)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("annotate_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("İşaretle ve Düzenle", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    text = if (isZoomInspectMode) {
                        "Gezinme modu açık • çizmek için tekrar dokunun"
                    } else {
                        when (activeTool) {
                            AnnotationTool.HIGHLIGHT -> "Sürükleyerek vurgulayın • 2 parmakla yakınlaştırın"
                            AnnotationTool.PEN -> "Kalemle çizin • 2 parmakla yakınlaştırın"
                            AnnotationTool.LINE -> if (lineSnap45) "Düz çizgi (45° kilitli) • 2 parmakla yakınlaştırın" else "Serbest açılı düz çizgi çizin"
                            AnnotationTool.REDACT -> "Hassas bilgiyi kapatmak için kutu çizin"
                            AnnotationTool.NOTE -> "Metin veya tarih damgası ekleyip sürükleyin"
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isZoomInspectMode) ScannerLaserCyan else Color.White.copy(alpha = 0.68f),
                    maxLines = 1
                )
            }
            IconButton(
                onClick = {
                    if (isZoomInspectMode) {
                        isZoomInspectMode = false
                    } else if (zoomScale < 1.15f) {
                        zoomScale = 2.25f
                        isZoomInspectMode = true
                    } else {
                        isZoomInspectMode = true
                    }
                },
                modifier = Modifier.testTag("annotate_zoom_toggle")
            ) {
                Icon(
                    imageVector = if (isZoomInspectMode) Icons.Rounded.PanTool else Icons.Rounded.ZoomIn,
                    contentDescription = if (isZoomInspectMode) "Çizim moduna dön" else "Yakınlaştır ve gezin",
                    tint = if (isZoomInspectMode || zoomScale > 1.05f) ScannerLaserCyan else Color.White
                )
            }
            IconButton(
                onClick = ::undoLast,
                enabled = undoStack.isNotEmpty(),
                modifier = Modifier.testTag("annotate_undo_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Geri al",
                    tint = if (undoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.3f)
                )
            }
            IconButton(
                onClick = ::redoLast,
                enabled = redoStack.isNotEmpty(),
                modifier = Modifier.testTag("annotate_redo_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Yinele",
                    tint = if (redoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.3f)
                )
            }
            IconButton(
                onClick = ::clearAll,
                enabled = hasAnyChanges,
                modifier = Modifier.testTag("annotate_clear_button")
            ) {
                Icon(
                    Icons.Rounded.CleaningServices,
                    contentDescription = "Temizle",
                    tint = if (hasAnyChanges) Color.White else Color.White.copy(alpha = 0.3f)
                )
            }
        }

        // Interactive Page Canvas Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val pBmp = pageBitmap
            if (pBmp == null) {
                CircularProgressIndicator(color = ScannerLaserCyan)
            } else {
                val pImage = remember(pBmp) { pBmp.asImageBitmap() }
                val density = LocalDensity.current

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val boxW = with(density) { maxWidth.toPx() }
                    val boxH = with(density) { maxHeight.toPx() }
                    val imgW = pBmp.width.toFloat().coerceAtLeast(1f)
                    val imgH = pBmp.height.toFloat().coerceAtLeast(1f)
                    val pageAspect = (imgW / imgH).coerceAtLeast(0.1f)
                    val fitScale = min(boxW / imgW, boxH / imgH)
                    val drawW = imgW * fitScale
                    val drawH = imgH * fitScale
                    val minDraw = min(drawW, drawH).coerceAtLeast(1f)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            // Always-on 2-finger pinch-zoom & pan in viewport pixel space
                            .pointerInput(boxW, boxH, drawW, drawH) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    var pinchActive = false
                                    do {
                                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2) {
                                            if (!pinchActive) {
                                                pinchActive = true
                                                // Cancel accidental 1-finger stroke when pinching starts
                                                activeStrokePoints.clear()
                                                dragRectStart = null
                                                dragRectEnd = null
                                                dragLineStart = null
                                                dragLineEnd = null
                                            }
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            val nextScale = clampAnnotationZoom(zoomScale * zoomChange, 1f, 5f)
                                            val (clampedX, clampedY) = clampAnnotationPanOffset(
                                                offsetX = panOffset.x + panChange.x,
                                                offsetY = panOffset.y + panChange.y,
                                                viewportWidth = boxW,
                                                viewportHeight = boxH,
                                                contentWidth = drawW,
                                                contentHeight = drawH,
                                                scale = nextScale
                                            )
                                            zoomScale = nextScale
                                            panOffset = Offset(clampedX, clampedY)
                                            event.changes.forEach { it.consume() }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                            // 1-finger pan when user explicitly enables pan/inspect mode
                            .pointerInput(isZoomInspectMode, boxW, boxH, drawW, drawH) {
                                if (!isZoomInspectMode) return@pointerInput
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = clampAnnotationZoom(zoomScale * zoom, 1f, 5f)
                                    val (clampedX, clampedY) = clampAnnotationPanOffset(
                                        offsetX = panOffset.x + pan.x,
                                        offsetY = panOffset.y + pan.y,
                                        viewportWidth = boxW,
                                        viewportHeight = boxH,
                                        contentWidth = drawW,
                                        contentHeight = drawH,
                                        scale = nextScale
                                    )
                                    zoomScale = nextScale
                                    panOffset = Offset(clampedX, clampedY)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(
                                    width = with(density) { drawW.toDp() },
                                    height = with(density) { drawH.toDp() }
                                )
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                }
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                        ) {
                            Image(
                                bitmap = pImage,
                                contentDescription = "Düzenlenecek sayfa",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Drawing, Straight-Line & Redaction Canvas Layer
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(
                                        activeTool,
                                        selectedPenColor,
                                        selectedHighlightColor,
                                        penWidthFraction,
                                        highlightWidthFraction,
                                        lineSnap45,
                                        pageAspect,
                                        isZoomInspectMode
                                    ) {
                                        if (isZoomInspectMode || activeTool == AnnotationTool.NOTE) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                val np = NormPoint(
                                                    (start.x / drawW).coerceIn(0f, 1f),
                                                    (start.y / drawH).coerceIn(0f, 1f)
                                                )
                                                when (activeTool) {
                                                    AnnotationTool.REDACT -> {
                                                        dragRectStart = np
                                                        dragRectEnd = np
                                                    }
                                                    AnnotationTool.LINE -> {
                                                        dragLineStart = np
                                                        dragLineEnd = np
                                                    }
                                                    else -> {
                                                        activeStrokePoints.clear()
                                                        activeStrokePoints.add(np)
                                                    }
                                                }
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val np = NormPoint(
                                                    (change.position.x / drawW).coerceIn(0f, 1f),
                                                    (change.position.y / drawH).coerceIn(0f, 1f)
                                                )
                                                when (activeTool) {
                                                    AnnotationTool.REDACT -> dragRectEnd = np
                                                    AnnotationTool.LINE -> {
                                                        val startPt = dragLineStart ?: np
                                                        dragLineEnd = snapLineEndPoint(
                                                            start = startPt,
                                                            end = np,
                                                            snapEnabled = lineSnap45,
                                                            aspectRatioWidthOverHeight = pageAspect
                                                        )
                                                    }
                                                    else -> activeStrokePoints.add(np)
                                                }
                                            },
                                            onDragEnd = {
                                                when (activeTool) {
                                                    AnnotationTool.REDACT -> {
                                                        val s = dragRectStart
                                                        val e = dragRectEnd
                                                        if (s != null && e != null) {
                                                            val left = min(s.x, e.x)
                                                            val top = min(s.y, e.y)
                                                            val right = max(s.x, e.x)
                                                            val bottom = max(s.y, e.y)
                                                            if (right - left > 0.02f && bottom - top > 0.015f) {
                                                                val box = NormalizedRectBox(left, top, right, bottom)
                                                                redactions.add(box)
                                                                undoStack.add(AnnotationAction.AddRedaction(box))
                                                                redoStack.clear()
                                                            }
                                                        }
                                                        dragRectStart = null
                                                        dragRectEnd = null
                                                    }
                                                    AnnotationTool.LINE -> {
                                                        val s = dragLineStart
                                                        val e = dragLineEnd
                                                        if (s != null && e != null && computeStraightLineLengthFraction(s, e) > 0.018f) {
                                                            val stroke = NormalizedStroke(
                                                                points = listOf(s, e),
                                                                argbColor = selectedPenColor.toArgb(),
                                                                widthFraction = penWidthFraction,
                                                                isHighlighter = false
                                                            )
                                                            strokes.add(stroke)
                                                            undoStack.add(AnnotationAction.AddStroke(stroke))
                                                            redoStack.clear()
                                                        }
                                                        dragLineStart = null
                                                        dragLineEnd = null
                                                    }
                                                    else -> {
                                                        if (activeStrokePoints.size >= 2) {
                                                            val isHi = activeTool == AnnotationTool.HIGHLIGHT
                                                            val stroke = NormalizedStroke(
                                                                points = activeStrokePoints.toList(),
                                                                argbColor = if (isHi) selectedHighlightColor.toArgb() else selectedPenColor.toArgb(),
                                                                widthFraction = if (isHi) highlightWidthFraction else penWidthFraction,
                                                                isHighlighter = isHi
                                                            )
                                                            strokes.add(stroke)
                                                            undoStack.add(AnnotationAction.AddStroke(stroke))
                                                            redoStack.clear()
                                                        }
                                                        activeStrokePoints.clear()
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                activeStrokePoints.clear()
                                                dragRectStart = null
                                                dragRectEnd = null
                                                dragLineStart = null
                                                dragLineEnd = null
                                            }
                                        )
                                    }
                            ) {
                            // Committed highlighters (smooth Bezier curves)
                            strokes.filter { it.isHighlighter }.forEach { s ->
                                if (s.points.size >= 2) {
                                    val pts = s.points.map { Offset(it.x * size.width, it.y * size.height) }
                                    val path = Path().apply {
                                        moveTo(pts.first().x, pts.first().y)
                                        computeSmoothQuadraticSegments(pts).forEach { seg ->
                                            quadraticTo(seg.controlX, seg.controlY, seg.endX, seg.endY)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = Color(s.argbColor).copy(alpha = highlightOpacity),
                                        style = Stroke(
                                            width = (s.widthFraction * minDraw).coerceAtLeast(6f),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                            // Committed pen strokes (smooth Bezier curves)
                            strokes.filter { !it.isHighlighter }.forEach { s ->
                                if (s.points.size >= 2) {
                                    val pts = s.points.map { Offset(it.x * size.width, it.y * size.height) }
                                    val path = Path().apply {
                                        moveTo(pts.first().x, pts.first().y)
                                        computeSmoothQuadraticSegments(pts).forEach { seg ->
                                            quadraticTo(seg.controlX, seg.controlY, seg.endX, seg.endY)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = Color(s.argbColor),
                                        style = Stroke(
                                            width = (s.widthFraction * minDraw).coerceAtLeast(2.5f),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                            // Active stroke live preview (smooth Bezier curves)
                            if (activeStrokePoints.size >= 2) {
                                val isHi = activeTool == AnnotationTool.HIGHLIGHT
                                val pts = activeStrokePoints.map { Offset(it.x * size.width, it.y * size.height) }
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    computeSmoothQuadraticSegments(pts).forEach { seg ->
                                        quadraticTo(seg.controlX, seg.controlY, seg.endX, seg.endY)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = if (isHi) selectedHighlightColor.copy(alpha = highlightOpacity) else selectedPenColor,
                                    style = Stroke(
                                        width = ((if (isHi) highlightWidthFraction else penWidthFraction) * minDraw).coerceAtLeast(3f),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                            // Committed manual redactions
                            redactions.forEach { box ->
                                drawRect(
                                    color = Color(box.argbColor),
                                    topLeft = Offset(box.left * size.width, box.top * size.height),
                                    size = Size(
                                        (box.right - box.left) * size.width,
                                        (box.bottom - box.top) * size.height
                                    )
                                )
                            }
                            // AI-detected PII redaction boxes (solid black + subtle cyan frame for review)
                            state.detectedPiiItems.forEach { item ->
                                val bx = item.left * size.width
                                val by = item.top * size.height
                                val bw = (item.right - item.left) * size.width
                                val bh = (item.bottom - item.top) * size.height
                                if (item.isSelected) {
                                    drawRect(
                                        color = Color.Black.copy(alpha = 0.92f),
                                        topLeft = Offset(bx, by),
                                        size = Size(bw, bh)
                                    )
                                    drawRect(
                                        color = ScannerLaserCyan,
                                        topLeft = Offset(bx, by),
                                        size = Size(bw, bh),
                                        style = Stroke(width = 1.8.dp.toPx())
                                    )
                                } else {
                                    drawRect(
                                        color = ScannerWarningAmber.copy(alpha = 0.45f),
                                        topLeft = Offset(bx, by),
                                        size = Size(bw, bh),
                                        style = Stroke(width = 1.4.dp.toPx())
                                    )
                                }
                            }
                            // Active straight-line live preview with endpoint anchors
                            val ls = dragLineStart
                            val le = dragLineEnd
                            if (ls != null && le != null) {
                                val startPx = Offset(ls.x * size.width, ls.y * size.height)
                                val endPx = Offset(le.x * size.width, le.y * size.height)
                                drawLine(
                                    color = selectedPenColor,
                                    start = startPx,
                                    end = endPx,
                                    strokeWidth = (penWidthFraction * minDraw).coerceAtLeast(3f),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = ScannerLaserCyan,
                                    radius = 5.dp.toPx() / zoomScale.coerceAtLeast(1f),
                                    center = startPx
                                )
                                drawCircle(
                                    color = ScannerLaserCyan,
                                    radius = 5.dp.toPx() / zoomScale.coerceAtLeast(1f),
                                    center = endPx
                                )
                            }
                            // Active redaction preview
                            val rs = dragRectStart
                            val re = dragRectEnd
                            if (rs != null && re != null) {
                                val left = min(rs.x, re.x) * size.width
                                val top = min(rs.y, re.y) * size.height
                                val w = (max(rs.x, re.x) - min(rs.x, re.x)) * size.width
                                val h = (max(rs.y, re.y) - min(rs.y, re.y)) * size.height
                                drawRect(color = Color.Black.copy(alpha = 0.78f), topLeft = Offset(left, top), size = Size(w, h))
                                drawRect(
                                    color = ScannerLaserCyan,
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }

                        // Draggable Text & Date Stamps Layer
                        textNotes.forEachIndexed { idx, note ->
                            val xPx = note.centerX * drawW
                            val yPx = note.centerY * drawH
                            val textColor = Color(note.argbColor)
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (xPx - 64.dp.toPx()).roundToInt(),
                                            (yPx - 18.dp.toPx()).roundToInt()
                                        )
                                    }
                                    .pointerInput(note.id, drawW, drawH) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val current = textNotes.getOrNull(idx) ?: return@detectDragGestures
                                            textNotes[idx] = current.copy(
                                                centerX = (current.centerX + dragAmount.x / drawW).coerceIn(0.08f, 0.92f),
                                                centerY = (current.centerY + dragAmount.y / drawH).coerceIn(0.06f, 0.94f)
                                            )
                                        }
                                    }
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.92f),
                                    border = BorderStroke(1.5.dp, textColor),
                                    shape = RoundedCornerShape(8.dp),
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = note.text,
                                            color = textColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.08f))
                                                .clickable {
                                                    textNotes.removeAll { it.id == note.id }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Notu kaldır",
                                                tint = textColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                        // Floating Zoom HUD pill when zoomed in
                        if (zoomScale > 1.04f) {
                            Surface(
                                color = StudioSurfaceDark.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .testTag("annotate_zoom_hud")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                                ) {
                                    Text(
                                        text = "%${(zoomScale * 100f).roundToInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ScannerLaserCyan
                                    )
                                    IconButton(
                                        onClick = {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                            isZoomInspectMode = false
                                        },
                                        modifier = Modifier.testTag("annotate_zoom_reset")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ZoomOutMap,
                                            contentDescription = "Yakınlaştırmayı sıfırla",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.isScanningPii) {
                Surface(
                    color = StudioSurfaceDark.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = ScannerLaserCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "T.C. Kimlik, IBAN ve telefonlar taranıyor…",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Bottom Markup Toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScannerHudSurface)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Contextual Color / Size / Quick Note Actions
            when (activeTool) {
                AnnotationTool.HIGHLIGHT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            highlightColors.forEach { c ->
                                val selected = c == selectedHighlightColor
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedHighlightColor = c }
                                )
                            }
                            HIGHLIGHTER_BRUSH_PRESETS.forEach { preset ->
                                val isSel = kotlin.math.abs(highlightWidthFraction - preset.widthFraction) < 0.006f
                                Surface(
                                    onClick = { highlightWidthFraction = preset.widthFraction },
                                    color = if (isSel) ScannerLaserCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, if (isSel) ScannerLaserCyan else Color.White.copy(alpha = 0.16f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .weight(1f)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSel) ScannerLaserCyan else Color.White.copy(alpha = 0.85f),
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Opaklık %${(highlightOpacity * 100).roundToInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Slider(
                                value = highlightOpacity,
                                onValueChange = { highlightOpacity = it },
                                valueRange = 0.20f..0.65f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ScannerLaserCyan,
                                    activeTrackColor = ScannerLaserCyan
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("annotate_highlight_opacity_slider")
                            )
                        }
                    }
                }
                AnnotationTool.PEN -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            penColors.forEach { c ->
                                val selected = c == selectedPenColor
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedPenColor = c }
                                )
                            }
                            PEN_BRUSH_PRESETS.forEach { preset ->
                                val isSel = kotlin.math.abs(penWidthFraction - preset.widthFraction) < 0.002f
                                Surface(
                                    onClick = { penWidthFraction = preset.widthFraction },
                                    color = if (isSel) ScannerLaserCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, if (isSel) ScannerLaserCyan else Color.White.copy(alpha = 0.16f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .weight(1f)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSel) ScannerLaserCyan else Color.White.copy(alpha = 0.85f),
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Slider(
                            value = penWidthFraction,
                            onValueChange = { penWidthFraction = it },
                            valueRange = 0.004f..0.020f,
                            colors = SliderDefaults.colors(
                                thumbColor = ScannerLaserCyan,
                                activeTrackColor = ScannerLaserCyan
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                AnnotationTool.LINE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            penColors.forEach { c ->
                                val selected = c == selectedPenColor
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedPenColor = c }
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            FilterChip(
                                selected = lineSnap45,
                                onClick = { lineSnap45 = !lineSnap45 },
                                label = {
                                    Text(
                                        text = "45° Kilit",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ScannerLaserCyan.copy(alpha = 0.24f),
                                    selectedLabelColor = ScannerLaserCyan,
                                    containerColor = Color.White.copy(alpha = 0.08f),
                                    labelColor = Color.White.copy(alpha = 0.8f)
                                ),
                                modifier = Modifier.testTag("annotate_line_snap_toggle")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PEN_BRUSH_PRESETS.forEach { preset ->
                                val isSel = kotlin.math.abs(penWidthFraction - preset.widthFraction) < 0.002f
                                Surface(
                                    onClick = { penWidthFraction = preset.widthFraction },
                                    color = if (isSel) ScannerLaserCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, if (isSel) ScannerLaserCyan else Color.White.copy(alpha = 0.16f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .weight(1f)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSel) ScannerLaserCyan else Color.White.copy(alpha = 0.85f),
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                AnnotationTool.REDACT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onScanPii,
                                enabled = !state.isScanningPii && pageBitmap != null,
                                color = ScannerLaserCyan.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, ScannerLaserCyan),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("annotate_ai_pii_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (state.isScanningPii) {
                                        CircularProgressIndicator(
                                            color = ScannerLaserCyan,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.PrivacyTip,
                                            contentDescription = "YZ ile Gizli Bilgileri Tara",
                                            tint = ScannerLaserCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = if (state.isScanningPii) "Taranıyor…" else "YZ Gizli Tara",
                                        color = ScannerLaserCyan,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = "T.C., IBAN ve telefonu otomatik bulur; elle kutu da çizebilirsiniz.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f),
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (state.piiError != null) {
                            Surface(
                                onClick = onDismissPiiError,
                                color = ErrorContainerDark.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = state.piiError,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Hatayı kapat",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (state.detectedPiiItems.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(state.detectedPiiItems, key = { it.id }) { item ->
                                    FilterChip(
                                        selected = item.isSelected,
                                        onClick = { onTogglePiiItem(item.id) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (item.isSelected) Icons.Rounded.Check else Icons.Rounded.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "${item.category.label}: ${item.maskedPreview}",
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ScannerLaserCyan.copy(alpha = 0.24f),
                                            selectedLabelColor = ScannerLaserCyan,
                                            selectedLeadingIconColor = ScannerLaserCyan,
                                            containerColor = Color.White.copy(alpha = 0.08f),
                                            labelColor = Color.White.copy(alpha = 0.72f),
                                            iconColor = Color.White.copy(alpha = 0.72f)
                                        ),
                                        modifier = Modifier.testTag("pii_chip_${item.category.key.lowercase()}")
                                    )
                                }
                            }
                        } else if (state.piiScannedOnce && !state.isScanningPii && state.piiError == null) {
                            Text(
                                text = "Otomatik taramada gizli veri bulunmadı. Elle kutu çizebilirsiniz.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
                AnnotationTool.NOTE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { showNoteDialog = true },
                                color = ScannerLaserCyan.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, ScannerLaserCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null, tint = ScannerLaserCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Metin / Damga", color = ScannerLaserCyan, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Surface(
                                onClick = {
                                    val today = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
                                    val (cx, cy) = computeStaggeredStampPosition(textNotes.size)
                                    val stamp = NormalizedTextStamp(
                                        id = UUID.randomUUID().toString(),
                                        text = today,
                                        centerX = cx,
                                        centerY = cy,
                                        argbColor = selectedPenColor.toArgb()
                                    )
                                    textNotes.add(stamp)
                                    undoStack.add(AnnotationAction.AddText(stamp))
                                    redoStack.clear()
                                },
                                color = Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Bugünün Tarihi", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        AnnotateQuickStampsBar(
                            onStampSelected = { preset ->
                                val (cx, cy) = computeStaggeredStampPosition(textNotes.size)
                                val stamp = NormalizedTextStamp(
                                    id = UUID.randomUUID().toString(),
                                    text = preset.label,
                                    centerX = cx,
                                    centerY = cy,
                                    argbColor = preset.argbColor
                                )
                                textNotes.add(stamp)
                                undoStack.add(AnnotationAction.AddText(stamp))
                                redoStack.clear()
                            }
                        )
                    }
                }
            }

            // Tool Switcher Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnnotationTool.entries.forEach { tool ->
                    val selected = tool == activeTool
                    Surface(
                        onClick = { activeTool = tool },
                        color = if (selected) ScannerLaserCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.14f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("annotate_tool_${tool.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.label,
                                tint = if (selected) ScannerLaserCyan else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tool.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ScannerLaserCyan else Color.White.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val combinedRedactions = redactions.toList() + selectedAiPiiBoxes.map {
                        NormalizedRectBox(
                            left = it.left,
                            top = it.top,
                            right = it.right,
                            bottom = it.bottom
                        )
                    }
                    onApply(strokes.toList(), combinedRedactions, textNotes.toList())
                },
                enabled = !state.isSaving && pageBitmap != null && hasAnyChanges,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScannerLaserCyan,
                    contentColor = OnOpticalTealDark
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("annotate_save_button")
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        color = OnOpticalTealDark,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kaydediliyor…", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasAnyChanges) "İşaretleri Kaydet" else "Sayfa Üzerinde İşaretleyin",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showNoteDialog) {
        var text by remember { mutableStateOf("") }
        val presets = listOf("ONAYLANDI", "ÖDENDİ", "ASLI GİBİDİR", "İNCELENDİ", "TASLAK")
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Not veya Damga Ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text("Örn. ÖDENDİ veya kısa not") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.take(3).forEach { p ->
                            Surface(
                                onClick = { text = p },
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = p,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.drop(3).forEach { p ->
                            Surface(
                                onClick = { text = p },
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = p,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = text.isNotBlank(),
                    onClick = {
                        val stamp = NormalizedTextStamp(
                            id = UUID.randomUUID().toString(),
                            text = text.trim(),
                            centerX = 0.5f,
                            centerY = 0.35f,
                            argbColor = selectedPenColor.toArgb()
                        )
                        textNotes.add(stamp)
                        undoStack.add(AnnotationAction.AddText(stamp))
                        redoStack.clear()
                        showNoteDialog = false
                    }
                ) { Text("Ekle") }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("İptal") }
            }
        )
    }
}
