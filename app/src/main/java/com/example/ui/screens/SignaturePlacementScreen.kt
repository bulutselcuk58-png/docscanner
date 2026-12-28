package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.SignatureEntity
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.SignatureStampPreset
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import com.example.ui.theme.StudioBackgroundDark
import com.example.viewmodel.SignaturePlacementState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun SignaturePlacementScreen(
    state: SignaturePlacementState?,
    signatures: List<SignatureEntity>,
    onSelectSignature: (SignatureEntity) -> Unit,
    onToggleTargetPage: (Long) -> Unit = {},
    onSelectAllPages: () -> Unit = {},
    onSelectOnlyCurrentPage: () -> Unit = {},
    onOpenStudio: () -> Unit,
    onApply: (SignatureEntity, Float, Float, Float, String, String, Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    if (state == null) {
        Box(modifier = Modifier.fillMaxSize().background(StudioBackgroundDark), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ScannerLaserCyan)
        }
        return
    }

    val activeSig = state.selectedSignature ?: signatures.firstOrNull()
    val selectedPageCount = state.selectedPageIds.size.coerceAtLeast(1)
    val allPagesSelected = state.allPages.isNotEmpty() && state.selectedPageIds.size == state.allPages.size

    var pageBitmap by remember(state.page.processedPath) { mutableStateOf<Bitmap?>(null) }
    var sigBitmap by remember(activeSig?.imagePath) { mutableStateOf<Bitmap?>(null) }

    var centerNormX by remember(state.page.id) { mutableFloatStateOf(0.72f) }
    var centerNormY by remember(state.page.id) { mutableFloatStateOf(0.84f) }
    var widthFraction by remember(state.page.id) { mutableFloatStateOf(0.34f) }

    val todayFormatted = remember {
        SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
    }
    var selectedPreset by remember { mutableStateOf(SignatureStampPreset.NONE) }
    var customStampText by remember { mutableStateOf("KONTROL EDİLDİ") }
    var dateText by remember { mutableStateOf(todayFormatted) }
    var includeDate by remember { mutableStateOf(false) }
    var stampColorLong by remember { mutableStateOf(0xFF1E3A8AL) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val effectiveStampText = when (selectedPreset) {
        SignatureStampPreset.NONE, SignatureStampPreset.DATE_ONLY -> ""
        SignatureStampPreset.CUSTOM -> customStampText.trim()
        else -> selectedPreset.stampText
    }
    val effectiveDateText = if (includeDate && selectedPreset != SignatureStampPreset.NONE) {
        dateText.trim()
    } else ""
    val stampColor = Color(stampColorLong)
    val stampColorArgb = stampColorLong.toInt()
    val stampPalette = remember {
        listOf(
            0xFF1E3A8AL to "Lacivert",
            0xFFB91C1CL to "Kırmızı",
            0xFF0F766EL to "Yeşil",
            0xFF0F172AL to "Siyah"
        )
    }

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
            .background(StudioBackgroundDark)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = !state.isApplyingBatch, modifier = Modifier.testTag("sig_place_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("İmza Yerleştir", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    text = if (state.allPages.size > 1) {
                        "Bir kez konumlandırın ve seçili sayfalara toplu uygulayın"
                    } else {
                        "Parmağınızla sürükleyin ve iki parmakla boyutlandırın"
                    },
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
                enabled = !state.isApplyingBatch,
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
                            val hasFooter = effectiveStampText.isNotEmpty() || effectiveDateText.isNotEmpty()
                            val footerH = if (hasFooter) (sigW * 0.24f).coerceIn(22f, 52f) else 0f
                            val totalH = sigH + footerH
                            val leftPx = (drawW * centerNormX - sigW / 2f).coerceIn(0f, (drawW - sigW).coerceAtLeast(0f))
                            val topPx = (drawH * centerNormY - totalH / 2f).coerceIn(0f, (drawH - totalH).coerceAtLeast(0f))

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                                    .size(
                                        width = with(density) { sigW.toDp() },
                                        height = with(density) { totalH.toDp() }
                                    )
                                    .border(
                                        width = 1.8.dp,
                                        color = ScannerLaserCyan,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .background(ScannerLaserCyan.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                    .pointerInput(drawW, drawH, hasFooter) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val newW = (widthFraction * zoom).coerceIn(0.14f, 0.72f)
                                            widthFraction = newW
                                            val newSigW = drawW * newW
                                            val newTotalH = newSigW * sigRatio + (if (hasFooter) (newSigW * 0.24f).coerceIn(22f, 52f) else 0f)
                                            val halfWNorm = newW / 2f
                                            val halfHNorm = (newTotalH / drawH) / 2f
                                            centerNormX = (centerNormX + pan.x / drawW)
                                                .coerceIn(halfWNorm, (1f - halfWNorm).coerceAtLeast(halfWNorm))
                                            centerNormY = (centerNormY + pan.y / drawH)
                                                .coerceIn(halfHNorm, (1f - halfHNorm).coerceAtLeast(halfHNorm))
                                        }
                                    }
                                    .testTag("draggable_signature_overlay")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        bitmap = sigImage,
                                        contentDescription = activeSig.label,
                                        contentScale = ContentScale.FillBounds,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .padding(4.dp)
                                    )
                                    if (hasFooter) {
                                        val stampLabel = buildString {
                                            if (effectiveStampText.isNotEmpty()) append(effectiveStampText)
                                            if (effectiveStampText.isNotEmpty() && effectiveDateText.isNotEmpty()) append(" • ")
                                            if (effectiveDateText.isNotEmpty()) append(effectiveDateText)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .padding(bottom = 3.dp, start = 3.dp, end = 3.dp)
                                                .then(
                                                    if (effectiveStampText.isNotEmpty()) {
                                                        Modifier
                                                            .background(stampColor.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                                                            .border(1.2.dp, stampColor, RoundedCornerShape(4.dp))
                                                    } else Modifier
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stampLabel,
                                                color = stampColor,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Multi-page Batch Signature Target Strip
            if (state.allPages.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Uygulanacak:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        item {
                            Surface(
                                onClick = {
                                    if (allPagesSelected) onSelectOnlyCurrentPage() else onSelectAllPages()
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (allPagesSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, if (allPagesSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier.testTag("sig_place_select_all_pages")
                            ) {
                                Text(
                                    text = if (allPagesSelected) "Sadece Bu" else "Tümü (${state.allPages.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (allPagesSelected) OnOpticalTealDark else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                        itemsIndexed(state.allPages, key = { _, p -> p.id }) { idx, p ->
                            val isSelected = p.id in state.selectedPageIds
                            Surface(
                                onClick = { onToggleTargetPage(p.id) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) ScannerLaserCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.testTag("sig_place_page_${idx + 1}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = ScannerLaserCyan,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = "S.${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.85f),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Size slider
            if (activeSig != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Boyut", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Spacer(modifier = Modifier.width(12.dp))
                    Slider(
                        value = widthFraction,
                        onValueChange = { widthFraction = it },
                        valueRange = 0.14f..0.72f,
                        enabled = !state.isApplyingBatch,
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
                        enabled = !state.isApplyingBatch,
                        color = ScannerLaserCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ScannerLaserCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(52.dp)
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
                        enabled = !state.isApplyingBatch,
                        color = Color.White,
                        border = BorderStroke(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) ScannerLaserCyan else Color.LightGray
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(width = 100.dp, height = 52.dp)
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

            // Quick Date & Stamp Preset Strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Kaşe / Tarih:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(SignatureStampPreset.entries, key = { it.key }) { preset ->
                            val isSelected = selectedPreset == preset
                            Surface(
                                onClick = {
                                    selectedPreset = preset
                                    includeDate = preset.defaultIncludeDate
                                    if (preset != SignatureStampPreset.NONE) {
                                        stampColorLong = preset.defaultColorArgb
                                    }
                                    if (preset == SignatureStampPreset.CUSTOM) {
                                        showCustomDialog = true
                                    }
                                },
                                enabled = !state.isApplyingBatch,
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) ScannerLaserCyan else Color.White.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("sig_stamp_${preset.key.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset.chipLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) OnOpticalTealDark else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
                if (selectedPreset != SignatureStampPreset.NONE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Renk:",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        stampPalette.forEach { (hex, label) ->
                            val active = stampColorLong == hex
                            Box(
                                modifier = Modifier
                                    .size(if (active) 24.dp else 20.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (active) 2.dp else 1.dp,
                                        color = if (active) ScannerLaserCyan else Color.White.copy(alpha = 0.5f),
                                        shape = CircleShape
                                    )
                                    .clickable { stampColorLong = hex }
                                    .testTag("sig_stamp_color_$label")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { showCustomDialog = true },
                            modifier = Modifier.testTag("sig_stamp_edit_button")
                        ) {
                            Text(
                                text = "Metin / Tarih Düzenle",
                                style = MaterialTheme.typography.labelSmall,
                                color = ScannerLaserCyan
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    activeSig?.let { sig ->
                        onApply(
                            sig,
                            centerNormX,
                            centerNormY,
                            widthFraction,
                            effectiveStampText,
                            effectiveDateText,
                            stampColorArgb
                        )
                    }
                },
                enabled = activeSig != null && pageBitmap != null && !state.isApplyingBatch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScannerLaserCyan,
                    contentColor = OnOpticalTealDark
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sig_place_apply_button")
            ) {
                if (state.isApplyingBatch) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = OnOpticalTealDark
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Uygulanıyor (${state.batchProgressCurrent}/${state.batchProgressTotal})…",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = if (activeSig != null) Icons.Rounded.Check else Icons.Rounded.Draw,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            activeSig == null -> "Önce İmza Oluşturun"
                            selectedPageCount > 1 -> "$selectedPageCount Sayfaya İmzayı Uygula"
                            selectedPreset != SignatureStampPreset.NONE -> "İmza ve Kaşeyi Uygula"
                            else -> "İmzayı Uygula"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showCustomDialog) {
        var draftStamp by remember { mutableStateOf(customStampText) }
        var draftDate by remember { mutableStateOf(dateText) }
        var draftIncludeDate by remember { mutableStateOf(includeDate) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Kaşe ve Tarih Ayarı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selectedPreset != SignatureStampPreset.DATE_ONLY) {
                        OutlinedTextField(
                            value = draftStamp,
                            onValueChange = { draftStamp = it.take(28) },
                            label = { Text("Kaşe Metni") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sig_custom_stamp_input")
                        )
                    }
                    OutlinedTextField(
                        value = draftDate,
                        onValueChange = { draftDate = it.take(16) },
                        label = { Text("Tarih Metni") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sig_custom_date_input")
                    )
                    Surface(
                        onClick = { draftIncludeDate = !draftIncludeDate },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (draftIncludeDate) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(if (draftIncludeDate) "Tarih gösteriliyor" else "Tarihi de ekle")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        customStampText = draftStamp.trim()
                        dateText = draftDate.trim()
                        includeDate = draftIncludeDate
                        showCustomDialog = false
                    },
                    modifier = Modifier.testTag("sig_custom_stamp_save")
                ) {
                    Text("Uygula")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }
}
