package com.example.ui.screens

import com.example.ui.theme.PaperSheetGuideMuted
import com.example.ui.theme.PaperSheetInkMuted

import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentToolsUtils
import kotlinx.coroutines.Dispatchers
import com.example.core.safeLaunchActivityResult
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdCardA4Screen(
    defaultTitle: String,
    initialFrontUri: Uri? = null,
    initialBackUri: Uri? = null,
    onOpenIdCamera: () -> Unit,
    onSaveDocument: (
        frontUri: Uri,
        backUri: Uri,
        title: String,
        includeBorder: Boolean,
        includeLabels: Boolean,
        watermarkText: String,
        watermarkColorArgb: Int,
        watermarkOpacity: Float,
        watermarkTiled: Boolean,
        watermarkIncludeDate: Boolean
    ) -> Unit,
    onSharePdf: (
        frontUri: Uri,
        backUri: Uri,
        title: String,
        includeBorder: Boolean,
        includeLabels: Boolean,
        watermarkText: String,
        watermarkColorArgb: Int,
        watermarkOpacity: Float,
        watermarkTiled: Boolean,
        watermarkIncludeDate: Boolean
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var frontUri by remember { mutableStateOf(initialFrontUri) }
    var backUri by remember { mutableStateOf(initialBackUri) }
    var title by remember { mutableStateOf(defaultTitle) }
    var includeBorder by remember { mutableStateOf(true) }
    var includeLabels by remember { mutableStateOf(true) }
    var watermarkEnabled by remember { mutableStateOf(true) }
    var watermarkText by remember { mutableStateOf("SADECE BANKA BAŞVURUSU İÇİNDİR") }
    var watermarkColorArgb by remember { mutableIntStateOf(AndroidColor.rgb(185, 28, 28)) }
    var watermarkOpacity by remember { mutableFloatStateOf(0.36f) }
    var watermarkTiled by remember { mutableStateOf(true) }
    var watermarkIncludeDate by remember { mutableStateOf(true) }
    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var isRenderingPreview by remember { mutableStateOf(false) }

    val colorOptions = listOf(
        AndroidColor.rgb(185, 28, 28) to "Kırmızı",
        AndroidColor.rgb(29, 78, 216) to "Lacivert",
        AndroidColor.rgb(15, 118, 110) to "Yeşil",
        AndroidColor.rgb(51, 65, 85) to "Koyu Gri"
    )

    val frontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) frontUri = uri }

    val backPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) backUri = uri }

    val effectiveWatermark = if (watermarkEnabled) watermarkText.trim() else ""

    LaunchedEffect(
        frontUri,
        backUri,
        includeBorder,
        includeLabels,
        effectiveWatermark,
        watermarkColorArgb,
        watermarkOpacity,
        watermarkTiled,
        watermarkIncludeDate
    ) {
        val fUri = frontUri
        val bUri = backUri
        if (fUri == null || bUri == null) {
            previewBitmap = null
            return@LaunchedEffect
        }
        isRenderingPreview = true
        val bmp = withContext(Dispatchers.Default) {
            val frontBmp = DocumentImageProcessor.loadBitmapFromUri(context, fUri, 900)
            val backBmp = DocumentImageProcessor.loadBitmapFromUri(context, bUri, 900)
            if (frontBmp != null && backBmp != null) {
                val composed = DocumentToolsUtils.stitchIdCardPages(
                    front = frontBmp,
                    back = backBmp,
                    includeBorder = includeBorder,
                    includeLabels = includeLabels,
                    watermarkText = effectiveWatermark,
                    outW = 827,
                    outH = 1170,
                    watermarkColorArgb = watermarkColorArgb,
                    watermarkOpacity = watermarkOpacity,
                    watermarkTiled = watermarkTiled,
                    watermarkIncludeDate = watermarkIncludeDate
                )
                frontBmp.recycle()
                backBmp.recycle()
                composed
            } else {
                frontBmp?.recycle()
                backBmp?.recycle()
                null
            }
        }
        previewBitmap = bmp
        isRenderingPreview = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("id_a4_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = { Text("Kimlik Ön-Arka A4") },
                actions = {
                    IconButton(
                        onClick = onOpenIdCamera,
                        modifier = Modifier.testTag("id_a4_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Kamera ile Kimlik Tara")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Front & Back Selection Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IdSidePickerCard(
                    label = "Ön Yüz",
                    isSelected = frontUri != null,
                    onClick = {
                        safeLaunchActivityResult(
                            context = context,
                            launcher = frontPicker,
                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            source = "Kimlik Ön Yüz Seç"
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("id_pick_front_button")
                )
                Surface(
                    onClick = {
                        val tmp = frontUri
                        frontUri = backUri
                        backUri = tmp
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("id_swap_sides_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "Ön ve arka yüzü değiştir",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IdSidePickerCard(
                    label = "Arka Yüz",
                    isSelected = backUri != null,
                    onClick = {
                        safeLaunchActivityResult(
                            context = context,
                            launcher = backPicker,
                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            source = "Kimlik Arka Yüz Seç"
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("id_pick_back_button")
                )
            }

            // Live A4 Preview Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .aspectRatio(210f / 297f)
                    .align(Alignment.CenterHorizontally)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isRenderingPreview -> CircularProgressIndicator()
                        previewBitmap != null -> Image(
                            bitmap = previewBitmap!!.asImageBitmap(),
                            contentDescription = "A4 kimlik önizleme",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Ön ve arka yüz fotoğraflarını seçin",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PaperSheetInkMuted
                            )
                            Text(
                                text = "A4 sayfasına oranlı ve güvenlik şeritli yerleştirilir",
                                style = MaterialTheme.typography.labelSmall,
                                color = PaperSheetGuideMuted
                            )
                        }
                    }
                }
            }

            // Document Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Belge Adı") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("id_a4_title_input")
            )

            // Layout & Purpose-Bound Security Strip Options
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kesik Çerçeve Çizgisi", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Kartların etrafına ince kılavuz çizgi ekler.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = includeBorder, onCheckedChange = { includeBorder = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ön / Arka Etiketleri", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Sayfa başlığı ve yüz etiketlerini yazar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = includeLabels, onCheckedChange = { includeLabels = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Amaca Özel Güvenlik Şeridi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Kimliğin başka amaçla kullanımını önleyen çapraz şerit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = watermarkEnabled,
                            onCheckedChange = { watermarkEnabled = it },
                            modifier = Modifier.testTag("id_a4_watermark_switch")
                        )
                    }
                    if (watermarkEnabled) {
                        val presets = listOf(
                            "SADECE BANKA BAŞVURUSU İÇİNDİR",
                            "SADECE KİRA SÖZLEŞMESİ İÇİNDİR",
                            "SADECE İŞ BAŞVURUSU İÇİNDİR",
                            "SADECE GSM / ABONELİK İÇİNDİR",
                            "SADECE NOTER İŞLEMİ İÇİNDİR",
                            "SADECE E-DEVLET / KURUM İÇİNDİR"
                        )
                        OutlinedTextField(
                            value = watermarkText,
                            onValueChange = { watermarkText = it.take(48) },
                            label = { Text("Kullanım Amacı Metni") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("id_a4_watermark_input")
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(presets) { preset ->
                                FilterChip(
                                    selected = watermarkText == preset,
                                    onClick = { watermarkText = preset },
                                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tekrarlı çapraz şerit (kırpmaya karşı)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = watermarkTiled,
                                onCheckedChange = { watermarkTiled = it },
                                modifier = Modifier.testTag("id_a4_watermark_tiled_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bugünün tarihini şeride ekle", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = watermarkIncludeDate,
                                onCheckedChange = { watermarkIncludeDate = it },
                                modifier = Modifier.testTag("id_a4_watermark_date_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Şerit Rengi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                colorOptions.forEach { (argb, name) ->
                                    val selected = watermarkColorArgb == argb
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { watermarkColorArgb = argb }
                                            .testTag("id_a4_wm_color_$name"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (selected) 28.dp else 22.dp)
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White,
                                                    shape = CircleShape
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Şerit Yoğunluğu", style = MaterialTheme.typography.labelMedium)
                                Text("${(watermarkOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                            }
                            Slider(
                                value = watermarkOpacity,
                                onValueChange = { watermarkOpacity = it },
                                valueRange = 0.18f..0.65f
                            )
                        }
                    }
                }
            }

            // Action Buttons
            val canExport = frontUri != null && backUri != null
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val f = frontUri ?: return@OutlinedButton
                        val b = backUri ?: return@OutlinedButton
                        onSharePdf(
                            f, b, title.ifBlank { defaultTitle }, includeBorder, includeLabels,
                            effectiveWatermark, watermarkColorArgb, watermarkOpacity, watermarkTiled, watermarkIncludeDate
                        )
                    },
                    enabled = canExport,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("id_a4_share_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF Paylaş")
                }
                Button(
                    onClick = {
                        val f = frontUri ?: return@Button
                        val b = backUri ?: return@Button
                        onSaveDocument(
                            f, b, title.ifBlank { defaultTitle }, includeBorder, includeLabels,
                            effectiveWatermark, watermarkColorArgb, watermarkOpacity, watermarkTiled, watermarkIncludeDate
                        )
                    },
                    enabled = canExport,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("id_a4_save_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kaydet")
                }
            }
        }
    }
}

@Composable
private fun IdSidePickerCard(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AddPhotoAlternate,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isSelected) "$label ✓" else label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
