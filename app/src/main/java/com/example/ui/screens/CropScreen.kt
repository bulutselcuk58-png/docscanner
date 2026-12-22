package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.scanner.DocumentQuad
import com.example.scanner.NormPoint
import com.example.scanner.PendingScanPage
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.ScannerLaserGlow
import com.example.ui.theme.ScannerWarningAmber
import com.example.viewmodel.AiCornerUiState
import com.example.viewmodel.CropEditorState
import java.io.File
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CropScreen(
    state: CropEditorState,
    pendingPages: List<PendingScanPage> = emptyList(),
    activePageIndex: Int = 0,
    onSelectPage: (Int) -> Unit = {},
    onQuadChange: (DocumentQuad) -> Unit,
    onRunAiDetect: () -> Unit,
    onSnapOnDevice: () -> Unit,
    onFullFrame: () -> Unit,
    onRotate90: () -> Unit,
    onSplitBookSpread: () -> Unit = {},
    onOneTapFixAndProceed: () -> Unit = {},
    onConfirmCrop: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1A))
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("crop_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.crop_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = if (pendingPages.size > 1) {
                        "Sayfa ${activePageIndex + 1} / ${pendingPages.size} • Köşeleri sürükleyerek ayarlayın"
                    } else {
                        "Köşeleri sürükleyerek belge sınırını ayarlayın"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // AI Status Banner
        AiDetectionStatusBanner(
            aiState = state.aiState,
            onRetryAi = onRunAiDetect
        )

        // Interactive Crop Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.isLoadingImage || state.bitmap == null -> {
                    CircularProgressIndicator(color = ScannerLaserCyan)
                }
                else -> {
                    InteractiveQuadCropper(
                        bitmap = state.bitmap,
                        quad = state.quad,
                        isAiAnalyzing = state.aiState is AiCornerUiState.Analyzing,
                        onQuadChange = onQuadChange,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Bottom Toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScannerHudSurface)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (pendingPages.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crop_batch_strip")
                ) {
                    itemsIndexed(pendingPages, key = { _, p -> p.id }) { idx, page ->
                        val isActive = idx == activePageIndex
                        Box(
                            modifier = Modifier
                                .size(width = 50.dp, height = 62.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = if (isActive) 2.5.dp else 1.dp,
                                    color = if (isActive) ScannerLaserCyan else Color.White.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable(enabled = !state.isWarping) { onSelectPage(idx) }
                                .testTag("crop_page_thumb_${idx + 1}")
                        ) {
                            AsyncImage(
                                model = File(page.originalPath),
                                contentDescription = "Sayfa ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = if (isActive) ScannerLaserCyan else Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(2.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActive) Color(0xFF042F2E) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            if (page.aiDetected) {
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
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CropToolItem(
                    icon = Icons.Rounded.AutoAwesome,
                    label = stringResource(R.string.crop_ai_btn),
                    tint = ScannerLaserCyan,
                    enabled = state.aiState !is AiCornerUiState.Analyzing && !state.isWarping,
                    onClick = onRunAiDetect,
                    modifier = Modifier.testTag("crop_ai_detect_button")
                )
                CropToolItem(
                    icon = Icons.Rounded.CropFree,
                    label = stringResource(R.string.crop_auto_btn),
                    enabled = !state.isWarping,
                    onClick = onSnapOnDevice,
                    modifier = Modifier.testTag("crop_auto_snap_button")
                )
                CropToolItem(
                    icon = Icons.Rounded.Fullscreen,
                    label = stringResource(R.string.crop_full_btn),
                    enabled = !state.isWarping,
                    onClick = onFullFrame,
                    modifier = Modifier.testTag("crop_full_button")
                )
                CropToolItem(
                    icon = Icons.AutoMirrored.Rounded.RotateRight,
                    label = stringResource(R.string.crop_rotate_btn),
                    enabled = !state.isWarping,
                    onClick = onRotate90,
                    modifier = Modifier.testTag("crop_rotate_button")
                )
                CropToolItem(
                    icon = Icons.Rounded.MenuBook,
                    label = "Kitap Böl",
                    enabled = state.bitmap != null && !state.isWarping,
                    onClick = onSplitBookSpread,
                    modifier = Modifier.testTag("crop_book_split_button")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOneTapFixAndProceed,
                    enabled = state.bitmap != null && !state.isWarping,
                    border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("crop_one_tap_fix_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Oto Düzelt & Gölge",
                        style = MaterialTheme.typography.labelLarge,
                        color = ScannerLaserCyan,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onConfirmCrop,
                    enabled = state.bitmap != null && !state.isWarping,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ScannerLaserCyan,
                        contentColor = Color(0xFF042F2E)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("crop_confirm_button")
                ) {
                    if (state.isWarping) {
                        CircularProgressIndicator(
                            color = Color(0xFF042F2E),
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Düzeltiliyor…", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    } else {
                        Text(
                            text = stringResource(R.string.crop_confirm_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiDetectionStatusBanner(
    aiState: AiCornerUiState,
    onRetryAi: () -> Unit
) {
    when (aiState) {
        AiCornerUiState.Idle -> Unit
        AiCornerUiState.Analyzing -> {
            Surface(
                color = ScannerLaserCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = ScannerLaserCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.crop_ai_analyzing),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
            }
        }
        is AiCornerUiState.Detected -> {
            Surface(
                color = Color(0xFF064E3B).copy(alpha = 0.72f),
                border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ScannerLaserCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "YZ Algılandı (%${aiState.confidence}) • ${aiState.suggestedCategory.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ScannerLaserCyan
                        )
                        Text(
                            text = aiState.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        is AiCornerUiState.Error -> {
            Surface(
                color = Color(0xFF451A03).copy(alpha = 0.85f),
                border = BorderStroke(1.dp, ScannerWarningAmber.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = ScannerWarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Tekrar",
                        style = MaterialTheme.typography.labelMedium,
                        color = ScannerWarningAmber,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onRetryAi() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CropToolItem(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alpha = if (enabled) 1f else 0.4f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint.copy(alpha = alpha),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint.copy(alpha = alpha)
        )
    }
}

@Composable
private fun InteractiveQuadCropper(
    bitmap: Bitmap,
    quad: DocumentQuad,
    isAiAnalyzing: Boolean,
    onQuadChange: (DocumentQuad) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val density = LocalDensity.current

    var activeCornerIndex by remember(bitmap) { mutableIntStateOf(-1) }
    var currentQuad by remember(bitmap, quad) { mutableStateOf(quad) }

    val scanTransition = rememberInfiniteTransition(label = "laserSweep")
    val sweepFraction by scanTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweepFraction"
    )

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val boxW = with(density) { maxWidth.toPx() }
        val boxH = with(density) { maxHeight.toPx() }

        val imgW = bitmap.width.toFloat().coerceAtLeast(1f)
        val imgH = bitmap.height.toFloat().coerceAtLeast(1f)
        val scale = min(boxW / imgW, boxH / imgH)
        val drawW = imgW * scale
        val drawH = imgH * scale
        val offsetX = (boxW - drawW) / 2f
        val offsetY = (boxH - drawH) / 2f

        val handleHitRadius = with(density) { 42.dp.toPx() }

        fun normToScreen(p: NormPoint) = Offset(
            offsetX + p.x * drawW,
            offsetY + p.y * drawH
        )

        fun screenToNorm(o: Offset) = NormPoint(
            ((o.x - offsetX) / drawW).coerceIn(0f, 1f),
            ((o.y - offsetY) / drawH).coerceIn(0f, 1f)
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(drawW, drawH, offsetX, offsetY) {
                    detectDragGestures(
                        onDragStart = { startPos ->
                            val corners = listOf(
                                normToScreen(currentQuad.topLeft),
                                normToScreen(currentQuad.topRight),
                                normToScreen(currentQuad.bottomRight),
                                normToScreen(currentQuad.bottomLeft)
                            )
                            var bestIdx = -1
                            var bestDist = handleHitRadius
                            corners.forEachIndexed { idx, pt ->
                                val d = hypot(startPos.x - pt.x, startPos.y - pt.y)
                                if (d < bestDist) {
                                    bestDist = d
                                    bestIdx = idx
                                }
                            }
                            activeCornerIndex = bestIdx
                        },
                        onDragEnd = {
                            activeCornerIndex = -1
                            onQuadChange(currentQuad)
                        },
                        onDragCancel = {
                            activeCornerIndex = -1
                        },
                        onDrag = { change, _ ->
                            if (activeCornerIndex in 0..3) {
                                change.consume()
                                val n = screenToNorm(change.position)
                                currentQuad = when (activeCornerIndex) {
                                    0 -> currentQuad.copy(topLeft = n)
                                    1 -> currentQuad.copy(topRight = n)
                                    2 -> currentQuad.copy(bottomRight = n)
                                    3 -> currentQuad.copy(bottomLeft = n)
                                    else -> currentQuad
                                }
                                onQuadChange(currentQuad)
                            }
                        }
                    )
                }
        ) {
            // Draw base bitmap
            drawImage(
                image = imageBitmap,
                dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
                dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt())
            )

            // AI Laser Scan Sweep Animation
            if (isAiAnalyzing) {
                val sweepY = offsetY + sweepFraction * drawH
                val bandH = 44.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ScannerLaserCyan.copy(alpha = 0.45f), Color.Transparent),
                        startY = sweepY - bandH / 2f,
                        endY = sweepY + bandH / 2f
                    ),
                    topLeft = Offset(offsetX, sweepY - bandH / 2f),
                    size = androidx.compose.ui.geometry.Size(drawW, bandH)
                )
                drawLine(
                    color = ScannerLaserCyan,
                    start = Offset(offsetX, sweepY),
                    end = Offset(offsetX + drawW, sweepY),
                    strokeWidth = 2.5.dp.toPx()
                )
            }

            val p1 = normToScreen(currentQuad.topLeft)
            val p2 = normToScreen(currentQuad.topRight)
            val p3 = normToScreen(currentQuad.bottomRight)
            val p4 = normToScreen(currentQuad.bottomLeft)

            val quadPath = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
                close()
            }

            // Fill translucent highlight inside selection
            drawPath(path = quadPath, color = ScannerLaserGlow.copy(alpha = 0.16f))
            // Crisp cyan frame
            drawPath(
                path = quadPath,
                color = ScannerLaserCyan,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Draw 4 draggable handles
            listOf(p1, p2, p3, p4).forEachIndexed { idx, pt ->
                val isActive = idx == activeCornerIndex
                val outerR = if (isActive) 18.dp.toPx() else 13.dp.toPx()
                val innerR = if (isActive) 8.dp.toPx() else 6.dp.toPx()
                drawCircle(
                    color = ScannerLaserCyan.copy(alpha = if (isActive) 0.35f else 0.25f),
                    radius = outerR + 4.dp.toPx(),
                    center = pt
                )
                drawCircle(color = ScannerLaserCyan, radius = outerR, center = pt)
                drawCircle(color = Color.White, radius = innerR, center = pt)
            }

            // Magnifier Loupe when dragging a corner
            if (activeCornerIndex in 0..3) {
                val activeNorm = when (activeCornerIndex) {
                    0 -> currentQuad.topLeft
                    1 -> currentQuad.topRight
                    2 -> currentQuad.bottomRight
                    else -> currentQuad.bottomLeft
                }
                val loupeR = 44.dp.toPx()
                val loupeCenter = Offset(
                    x = if (activeNorm.x < 0.5f) boxW - loupeR - 16.dp.toPx() else loupeR + 16.dp.toPx(),
                    y = loupeR + 16.dp.toPx()
                )
                val cropSize = (min(bitmap.width, bitmap.height) * 0.16f).roundToInt().coerceAtLeast(60)
                val srcX = (activeNorm.x * bitmap.width - cropSize / 2f).roundToInt()
                    .coerceIn(0, (bitmap.width - cropSize).coerceAtLeast(0))
                val srcY = (activeNorm.y * bitmap.height - cropSize / 2f).roundToInt()
                    .coerceIn(0, (bitmap.height - cropSize).coerceAtLeast(0))

                val loupePath = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = loupeCenter.x - loupeR,
                            top = loupeCenter.y - loupeR,
                            right = loupeCenter.x + loupeR,
                            bottom = loupeCenter.y + loupeR
                        )
                    )
                }
                drawPath(loupePath, color = Color.Black)
                drawContext.canvas.save()
                drawContext.canvas.clipPath(loupePath)
                drawImage(
                    image = imageBitmap,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(
                        cropSize.coerceAtMost(bitmap.width - srcX),
                        cropSize.coerceAtMost(bitmap.height - srcY)
                    ),
                    dstOffset = IntOffset(
                        (loupeCenter.x - loupeR).roundToInt(),
                        (loupeCenter.y - loupeR).roundToInt()
                    ),
                    dstSize = IntSize((loupeR * 2).roundToInt(), (loupeR * 2).roundToInt())
                )
                // Crosshair inside loupe
                drawLine(
                    ScannerLaserCyan,
                    Offset(loupeCenter.x - 14.dp.toPx(), loupeCenter.y),
                    Offset(loupeCenter.x + 14.dp.toPx(), loupeCenter.y),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    ScannerLaserCyan,
                    Offset(loupeCenter.x, loupeCenter.y - 14.dp.toPx()),
                    Offset(loupeCenter.x, loupeCenter.y + 14.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawContext.canvas.restore()
                drawCircle(
                    color = ScannerLaserCyan,
                    radius = loupeR,
                    center = loupeCenter,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
    }
}
