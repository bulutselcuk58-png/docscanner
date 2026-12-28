package com.example.ui.screens

import com.example.ui.theme.CheckerTileDark
import com.example.ui.theme.CheckerTileLight
import com.example.ui.theme.InkBlackSwatch
import com.example.ui.theme.InkBlueSwatch
import com.example.ui.theme.InkCrimsonSwatch
import com.example.ui.theme.InkTealSwatch
import com.example.ui.theme.PaperSheetGuideMuted
import com.example.ui.theme.PaperSheetInkDark

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.SignatureEntity
import com.example.ui.components.SignatureHistoryState
import com.example.ui.components.SignatureInputMode
import com.example.ui.components.SignatureStroke
import com.example.ui.components.TypedSignatureStyle
import com.example.ui.components.buildInitialsFromName
import com.example.ui.components.buildSignaturePresetLabel
import com.example.ui.components.computeSmoothQuadraticSegments
import com.example.ui.components.formatTurkishStampDate
import com.example.ui.components.pushSignatureStroke
import com.example.ui.components.redoSignatureStroke
import com.example.ui.components.undoSignatureStroke
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureStudioScreen(
    signatures: List<SignatureEntity>,
    onSaveSignature: (String, Bitmap) -> Unit,
    onDeleteSignature: (SignatureEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val inkColors = listOf(InkBlackSwatch, InkBlueSwatch, InkTealSwatch, InkCrimsonSwatch)
    var inputMode by remember { mutableStateOf(SignatureInputMode.DRAW) }
    var selectedColor by remember { mutableStateOf(inkColors.first()) }
    var strokeWidth by remember { mutableFloatStateOf(9f) }
    var label by remember { mutableStateOf("İmzam") }
    var canvasSize by remember { mutableStateOf(IntSize(900, 420)) }
    var showTransparentChecker by remember { mutableStateOf(true) }
    var redrawTrigger by remember { mutableIntStateOf(0) }

    // Draw mode state with full undo/redo history
    var history by remember { mutableStateOf(SignatureHistoryState()) }
    val currentPoints = remember { mutableStateListOf<Offset>() }

    // Typed cursive signature mode state
    var typedText by remember { mutableStateOf("") }
    var typedStyle by remember { mutableStateOf(TypedSignatureStyle.CLASSIC_ITALIC) }
    var typedSizeFactor by remember { mutableFloatStateOf(0.55f) }
    var includeFlourishLine by remember { mutableStateOf(true) }
    var includeDateStamp by remember { mutableStateOf(false) }

    val canSave = when (inputMode) {
        SignatureInputMode.DRAW -> history.strokes.isNotEmpty()
        SignatureInputMode.TYPED -> typedText.trim().isNotEmpty()
    }

    fun renderSignatureBitmap(): Bitmap {
        val w = canvasSize.width.coerceAtLeast(360)
        val h = canvasSize.height.coerceAtLeast(180)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        when (inputMode) {
            SignatureInputMode.DRAW -> {
                history.strokes.forEach { stroke ->
                    if (stroke.points.size < 2) return@forEach
                    val p = AndroidPath().apply {
                        moveTo(stroke.points.first().x, stroke.points.first().y)
                        val segments = computeSmoothQuadraticSegments(stroke.points)
                        segments.forEach { seg ->
                            quadTo(seg.controlX, seg.controlY, seg.endX, seg.endY)
                        }
                    }
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = stroke.colorArgb
                        style = Paint.Style.STROKE
                        strokeWidth = stroke.widthPx
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    canvas.drawPath(p, paint)
                }
            }
            SignatureInputMode.TYPED -> {
                drawTypedSignatureOnAndroidCanvas(
                    canvas = canvas,
                    width = w.toFloat(),
                    height = h.toFloat(),
                    text = typedText.trim(),
                    style = typedStyle,
                    colorArgb = selectedColor.toArgb(),
                    sizeFactor = typedSizeFactor,
                    includeFlourish = includeFlourishLine,
                    dateSubtitle = if (includeDateStamp) formatTurkishStampDate() else null
                )
            }
        }
        return bmp
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("signature_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = { Text("İmza Stüdyosu") },
                actions = {
                    IconButton(
                        onClick = { showTransparentChecker = !showTransparentChecker },
                        modifier = Modifier.testTag("signature_bg_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridOn,
                            contentDescription = if (showTransparentChecker) "Düz beyaz önizleme" else "Şeffaf PNG önizleme",
                            tint = if (showTransparentChecker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (inputMode == SignatureInputMode.DRAW) {
                        IconButton(
                            onClick = {
                                history = undoSignatureStroke(history)
                                redrawTrigger++
                            },
                            enabled = history.canUndo,
                            modifier = Modifier.testTag("signature_undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Son çizgiyi geri al"
                            )
                        }
                        IconButton(
                            onClick = {
                                history = redoSignatureStroke(history)
                                redrawTrigger++
                            },
                            enabled = history.canRedo,
                            modifier = Modifier.testTag("signature_redo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Çizgiyi yinele"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented mode toggle: Draw vs Typed Cursive Signature
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SignatureInputMode.entries.forEach { mode ->
                        val selected = mode == inputMode
                        Surface(
                            onClick = { inputMode = mode },
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("signature_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (mode == SignatureInputMode.DRAW) Icons.Rounded.Draw else Icons.Rounded.TextFields,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Signature Canvas / Live Transparent PNG Preview
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                ComposeCanvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasSize = it }
                        .then(
                            if (inputMode == SignatureInputMode.DRAW) {
                                Modifier.pointerInput(selectedColor, strokeWidth) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            currentPoints.clear()
                                            currentPoints.add(offset)
                                            redrawTrigger++
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            currentPoints.add(change.position)
                                            redrawTrigger++
                                        },
                                        onDragEnd = {
                                            if (currentPoints.size >= 2) {
                                                history = pushSignatureStroke(
                                                    history,
                                                    SignatureStroke(
                                                        points = currentPoints.toList(),
                                                        colorArgb = selectedColor.toArgb(),
                                                        widthPx = strokeWidth
                                                    )
                                                )
                                            }
                                            currentPoints.clear()
                                            redrawTrigger++
                                        },
                                        onDragCancel = {
                                            currentPoints.clear()
                                            redrawTrigger++
                                        }
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    if (showTransparentChecker) {
                        drawTransparencyCheckerboard(cellPx = 22f)
                    } else {
                        drawRect(color = Color.White)
                    }

                    // Baseline guide
                    drawLine(
                        color = PaperSheetGuideMuted.copy(alpha = 0.45f),
                        start = Offset(48f, size.height * 0.74f),
                        end = Offset(size.width - 48f, size.height * 0.74f),
                        strokeWidth = 2f
                    )

                    if (inputMode == SignatureInputMode.DRAW) {
                        val ignored = redrawTrigger
                        if (ignored >= 0) {
                            history.strokes.forEach { stroke ->
                                drawSmoothStroke(stroke.points, Color(stroke.colorArgb), stroke.widthPx)
                            }
                            if (currentPoints.size >= 2) {
                                drawSmoothStroke(currentPoints, selectedColor, strokeWidth)
                            }
                        }
                    } else {
                        val displayText = typedText.trim().ifEmpty { "Örnek İmza" }
                        val previewColor = if (typedText.trim().isEmpty()) {
                            selectedColor.copy(alpha = 0.30f)
                        } else {
                            selectedColor
                        }
                        drawTypedSignatureOnAndroidCanvas(
                            canvas = drawContext.canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            text = displayText,
                            style = typedStyle,
                            colorArgb = previewColor.toArgb(),
                            sizeFactor = typedSizeFactor,
                            includeFlourish = includeFlourishLine,
                            dateSubtitle = if (includeDateStamp) formatTurkishStampDate() else null
                        )
                    }
                }
            }

            if (inputMode == SignatureInputMode.TYPED) {
                OutlinedTextField(
                    value = typedText,
                    onValueChange = { typedText = it },
                    label = { Text("Ad Soyad veya Paraf") },
                    placeholder = { Text("Örn. Selçuk Bulut") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signature_typed_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TypedSignatureStyle.entries) { style ->
                        FilterChip(
                            selected = typedStyle == style,
                            onClick = { typedStyle = style },
                            label = { Text(style.label) },
                            modifier = Modifier.testTag("signature_style_${style.name.lowercase()}")
                        )
                    }
                }

                // Quick date/stamp & flourish controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "İmza altı çizgi",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = includeFlourishLine,
                        onCheckedChange = { includeFlourishLine = it },
                        modifier = Modifier.testTag("signature_flourish_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tarih damgası ekle (${formatTurkishStampDate()})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = includeDateStamp,
                        onCheckedChange = { includeDateStamp = it },
                        modifier = Modifier.testTag("signature_date_switch")
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                typedText = buildInitialsFromName(typedText.ifBlank { label })
                                label = "Paraf"
                            },
                            label = { Text("Paraf (${buildInitialsFromName(typedText.ifBlank { label })})") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                val today = formatTurkishStampDate()
                                typedText = "Onaylandı $today"
                                label = "Onay Damgası"
                            },
                            label = { Text("Onaylandı + Tarih") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                label = buildSignaturePresetLabel(typedText.ifBlank { "İmzam" }, includeDate = true)
                            },
                            label = { Text("Etikete Tarih Ekle") }
                        )
                    }
                }
            }

            // Ink Color & Stroke Width / Font Size
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    inkColors.forEach { c ->
                        val active = c == selectedColor
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (active) 3.dp else 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else Color.LightGray,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = c }
                        )
                    }
                }
                if (inputMode == SignatureInputMode.DRAW) {
                    Slider(
                        value = strokeWidth,
                        onValueChange = { strokeWidth = it },
                        valueRange = 4f..20f,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier.size(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size((strokeWidth * 0.9f).dp.coerceIn(6.dp, 20.dp))
                                .clip(CircleShape)
                                .background(selectedColor)
                        )
                    }
                } else {
                    Slider(
                        value = typedSizeFactor,
                        onValueChange = { typedSizeFactor = it },
                        valueRange = 0.30f..0.78f,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(typedSizeFactor * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("İmza Adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (inputMode == SignatureInputMode.DRAW) {
                            history = SignatureHistoryState()
                            currentPoints.clear()
                            redrawTrigger++
                        } else {
                            typedText = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("signature_clear_button")
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Temizle")
                }
                Button(
                    onClick = {
                        val bmp = renderSignatureBitmap()
                        val finalLabel = if (inputMode == SignatureInputMode.TYPED && label == "İmzam") {
                            buildSignaturePresetLabel(typedText, includeDate = includeDateStamp)
                        } else {
                            label.trim().ifBlank { "İmzam" }
                        }
                        onSaveSignature(finalLabel, bmp)
                        history = SignatureHistoryState()
                        currentPoints.clear()
                        if (inputMode == SignatureInputMode.TYPED) typedText = ""
                        redrawTrigger++
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_signature_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PNG Kaydet")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("Kayıtlı İmzalarım (${signatures.size})", style = MaterialTheme.typography.titleMedium)

            if (signatures.isEmpty()) {
                Text(
                    text = "Henüz kayıtlı imza yok. Çizip veya yazılı oluşturup kaydettiğinizde belgelerinize tek dokunuşla ekleyebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(signatures, key = { it.id }) { sig ->
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.width(168.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                ) {
                                    ComposeCanvas(modifier = Modifier.fillMaxSize()) {
                                        if (showTransparentChecker) {
                                            drawTransparencyCheckerboard(cellPx = 12f)
                                        } else {
                                            drawRect(color = Color.White)
                                        }
                                    }
                                    AsyncImage(
                                        model = File(sig.imagePath),
                                        contentDescription = sig.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = sig.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PaperSheetInkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onDeleteSignature(sig) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "İmzayı sil",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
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
}

private fun DrawScope.drawTransparencyCheckerboard(cellPx: Float) {
    val light = CheckerTileLight
    val dark = CheckerTileDark
    drawRect(color = light)
    val cols = (size.width / cellPx).toInt() + 1
    val rows = (size.height / cellPx).toInt() + 1
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            if ((r + c) % 2 == 1) {
                drawRect(
                    color = dark,
                    topLeft = Offset(c * cellPx, r * cellPx),
                    size = Size(cellPx, cellPx)
                )
            }
        }
    }
}

private fun DrawScope.drawSmoothStroke(
    points: List<Offset>,
    color: Color,
    widthPx: Float
) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        val segments = computeSmoothQuadraticSegments(points)
        segments.forEach { seg ->
            quadraticTo(seg.controlX, seg.controlY, seg.endX, seg.endY)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = widthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun drawTypedSignatureOnAndroidCanvas(
    canvas: Canvas,
    width: Float,
    height: Float,
    text: String,
    style: TypedSignatureStyle,
    colorArgb: Int,
    sizeFactor: Float,
    includeFlourish: Boolean,
    dateSubtitle: String?
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(
            Typeface.SERIF,
            if (style.isBold) Typeface.BOLD_ITALIC else Typeface.ITALIC
        )
        textSkewX = style.skewX
        letterSpacing = style.letterSpacingEm
    }

    val maxAllowedWidth = (width - 80f).coerceAtLeast(120f)
    var targetTextSize = (height * sizeFactor).coerceIn(36f, 148f)
    paint.textSize = targetTextSize
    val measured = paint.measureText(text).coerceAtLeast(1f)
    if (measured > maxAllowedWidth) {
        targetTextSize *= (maxAllowedWidth / measured)
        paint.textSize = targetTextSize
    }

    val baseY = if (dateSubtitle != null) height * 0.57f else height * 0.64f
    canvas.drawText(text, width * 0.5f, baseY, paint)

    if (includeFlourish) {
        val lineHalf = (paint.measureText(text) * 0.52f).coerceIn(70f, maxAllowedWidth * 0.52f)
        val fy = baseY + (targetTextSize * 0.16f)
        val flourishPath = AndroidPath().apply {
            moveTo(width * 0.5f - lineHalf, fy + 4f)
            quadTo(width * 0.5f, fy - 7f, width * 0.5f + lineHalf, fy + 2f)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            this.style = Paint.Style.STROKE
            strokeWidth = (targetTextSize * 0.045f).coerceIn(2.5f, 6f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(flourishPath, linePaint)
    }

    if (!dateSubtitle.isNullOrBlank()) {
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            alpha = 200
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = (height * 0.12f).coerceIn(18f, 34f)
        }
        canvas.drawText(dateSubtitle, width * 0.5f, height * 0.85f, datePaint)
    }
}
