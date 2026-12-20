package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.SignatureEntity
import com.example.scanner.DocumentImageProcessor
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.viewmodel.SignaturePlacementState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun SignaturePlacementScreen(
    state: SignaturePlacementState?,
    signatures: List<SignatureEntity>,
    onSelectSignature: (SignatureEntity) -> Unit,
    onOpenStudio: () -> Unit,
    onApply: (SignatureEntity, Float, Float, Float) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    if (state == null) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0F1A)), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ScannerLaserCyan)
        }
        return
    }

    val activeSig = state.selectedSignature ?: signatures.firstOrNull()

    var pageBitmap by remember(state.page.processedPath) { mutableStateOf<Bitmap?>(null) }
    var sigBitmap by remember(activeSig?.imagePath) { mutableStateOf<Bitmap?>(null) }

    var centerNormX by remember(state.page.id) { mutableFloatStateOf(0.72f) }
    var centerNormY by remember(state.page.id) { mutableFloatStateOf(0.84f) }
    var widthFraction by remember(state.page.id) { mutableFloatStateOf(0.34f) }

    LaunchedEffect(state.page.processedPath) {
        pageBitmap = withContext(Dispatchers.IO) {
            DocumentImageProcessor.loadBitmapFromFile(state.page.processedPath, 1600)
        }
    }

    LaunchedEffect(activeSig?.imagePath) {
        sigBitmap = if (activeSig != null) {
            withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(activeSig.imagePath)
            }
        } else null
    }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("sig_place_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("İmza Yerleştir", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    text = "Parmağınızla sürükleyin ve iki parmakla boyutlandırın",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
            IconButton(
                onClick = {
                    centerNormX = 0.72f
                    centerNormY = 0.84f
                    widthFraction = 0.34f
                },
                modifier = Modifier.testTag("sig_place_reset")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "Konumu sıfırla", tint = Color.White)
            }
        }

        // Interactive Page + Draggable Signature Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val pBmp = pageBitmap
            if (pBmp == null) {
                CircularProgressIndicator(color = ScannerLaserCyan)
            } else {
                val pImage = remember(pBmp) { pBmp.asImageBitmap() }
                val density = LocalDensity.current

                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val boxW = with(density) { maxWidth.toPx() }
                    val boxH = with(density) { maxHeight.toPx() }
                    val imgW = pBmp.width.toFloat().coerceAtLeast(1f)
                    val imgH = pBmp.height.toFloat().coerceAtLeast(1f)
                    val fitScale = min(boxW / imgW, boxH / imgH)
                    val drawW = imgW * fitScale
                    val drawH = imgH * fitScale

                    Box(
                        modifier = Modifier
                            .size(
                                width = with(density) { drawW.toDp() },
                                height = with(density) { drawH.toDp() }
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                    ) {
                        Image(
                            bitmap = pImage,
                            contentDescription = "Belge önizleme",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )

                        val sBmp = sigBitmap
                        if (activeSig != null && sBmp != null) {
                            val sigImage = remember(sBmp) { sBmp.asImageBitmap() }
                            val sigRatio = sBmp.height.toFloat() / sBmp.width.toFloat().coerceAtLeast(1f)
                            val sigW = (drawW * widthFraction).coerceIn(drawW * 0.14f, drawW * 0.72f)
                            val sigH = sigW * sigRatio
                            val leftPx = (drawW * centerNormX - sigW / 2f).coerceIn(0f, (drawW - sigW).coerceAtLeast(0f))
                            val topPx = (drawH * centerNormY - sigH / 2f).coerceIn(0f, (drawH - sigH).coerceAtLeast(0f))

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                                    .size(
                                        width = with(density) { sigW.toDp() },
                                        height = with(density) { sigH.toDp() }
                                    )
                                    .border(
                                        width = 1.8.dp,
                                        color = ScannerLaserCyan,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .background(ScannerLaserCyan.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                    .pointerInput(drawW, drawH) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val newW = (widthFraction * zoom).coerceIn(0.14f, 0.72f)
                                            widthFraction = newW
                                            val halfWNorm = newW / 2f
                                            val halfHNorm = ((drawW * newW * sigRatio) / drawH) / 2f
                                            centerNormX = (centerNormX + pan.x / drawW)
                                                .coerceIn(halfWNorm, (1f - halfWNorm).coerceAtLeast(halfWNorm))
                                            centerNormY = (centerNormY + pan.y / drawH)
                                                .coerceIn(halfHNorm, (1f - halfHNorm).coerceAtLeast(halfHNorm))
                                        }
                                    }
                                    .testTag("draggable_signature_overlay")
                            ) {
                                Image(
                                    bitmap = sigImage,
                                    contentDescription = activeSig.label,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                                // Corner anchor dots for precision feedback
                                listOf(
                                    Alignment.TopStart,
                                    Alignment.TopEnd,
                                    Alignment.BottomStart,
                                    Alignment.BottomEnd
                                ).forEach { corner ->
                                    Box(
                                        modifier = Modifier
                                            .align(corner)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(ScannerLaserCyan)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScannerHudSurface)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Size slider
            if (activeSig != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Boyut", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Spacer(modifier = Modifier.width(12.dp))
                    Slider(
                        value = widthFraction,
                        onValueChange = { widthFraction = it },
                        valueRange = 0.14f..0.72f,
                        colors = SliderDefaults.colors(
                            thumbColor = ScannerLaserCyan,
                            activeTrackColor = ScannerLaserCyan
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "%${(widthFraction * 100).roundToInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScannerLaserCyan
                    )
                }
            }

            // Signature Picker Row
            LazyRow(
                contentPadding = PaddingValues(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Surface(
                        onClick = onOpenStudio,
                        color = ScannerLaserCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ScannerLaserCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = ScannerLaserCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yeni", style = MaterialTheme.typography.labelMedium, color = ScannerLaserCyan)
                        }
                    }
                }
                items(signatures, key = { it.id }) { sig ->
                    val selected = activeSig?.id == sig.id
                    Surface(
                        onClick = { onSelectSignature(sig) },
                        color = Color.White,
                        border = BorderStroke(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) ScannerLaserCyan else Color.LightGray
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(width = 104.dp, height = 54.dp)
                    ) {
                        AsyncImage(
                            model = File(sig.imagePath),
                            contentDescription = sig.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(4.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    activeSig?.let { sig ->
                        onApply(sig, centerNormX, centerNormY, widthFraction)
                    }
                },
                enabled = activeSig != null && pageBitmap != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScannerLaserCyan,
                    contentColor = Color(0xFF042F2E)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sig_place_apply_button")
            ) {
                Icon(
                    imageVector = if (activeSig != null) Icons.Rounded.Check else Icons.Rounded.Draw,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (activeSig != null) "İmzayı Uygula" else "Önce İmza Oluşturun",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
