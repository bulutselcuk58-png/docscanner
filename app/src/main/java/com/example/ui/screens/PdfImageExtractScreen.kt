package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.scanner.PdfImageExtractMode
import com.example.viewmodel.PdfImageExtractUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfImageExtractScreen(
    state: PdfImageExtractUiState,
    onBack: () -> Unit,
    onPickPdfUri: (Uri) -> Unit,
    onModeSelect: (PdfImageExtractMode) -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAll: () -> Unit,
    onSaveSelectedToGallery: () -> Unit,
    onShareSelected: () -> Unit,
    onShareSelectedAsZip: () -> Unit,
    onToggleTextPage: (Int) -> Unit = {},
    onShareExtractedText: () -> Unit = {},
    onSaveExtractedTextToUri: (Uri) -> Unit = {},
    onCopiedTextNotice: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickPdfUri(uri)
    }

    val saveTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) onSaveExtractedTextToUri(uri)
    }

    BackHandler { onBack() }

    val isTextMode = state.mode == PdfImageExtractMode.TEXT_CONTENT
    val selectedImageCount = state.selectedIds.size
    val allImagesSelected = state.images.isNotEmpty() && selectedImageCount == state.images.size
    val nonBlankTextPages = remember(state.pageTexts) {
        state.pageTexts.filter { it.text.isNotBlank() }
    }
    val selectedTextCount = state.selectedTextPages.count { num -> nonBlankTextPages.any { it.pageNumber == num } }
    val allTextSelected = nonBlankTextPages.isNotEmpty() && selectedTextCount == nonBlankTextPages.size

    val defaultTxtFileName = remember(state.sourceLabel) {
        val base = state.sourceLabel
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace(Regex("[^a-zA-Z0-9ğüşöçıİĞÜŞÖÇ_-]+"), "_")
            .trim('_')
            .ifBlank { "pdf_metin" }
        "${base}_metin.txt"
    }

    val availableModes = remember(state.sourceUri) {
        if (state.sourceUri != null) {
            PdfImageExtractMode.entries
        } else {
            listOf(PdfImageExtractMode.RENDER_PAGES, PdfImageExtractMode.TEXT_CONTENT)
        }
    }

    var expandedTextPages by remember(state.sourceLabel, state.sourceUri, state.sourceDocumentId) {
        mutableStateOf<Set<Int>>(emptySet())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "PDF Metin & Görsel Çıkar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.sourceLabel.isNotBlank()) state.sourceLabel else "Görselleri, sayfaları veya metni ayır",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_img_extract_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                actions = {
                    val hasSelectableItems = if (isTextMode) nonBlankTextPages.isNotEmpty() else state.images.isNotEmpty()
                    if (hasSelectableItems) {
                        TextButton(
                            onClick = onSelectAll,
                            modifier = Modifier.testTag("pdf_img_select_all_button")
                        ) {
                            val isAll = if (isTextMode) allTextSelected else allImagesSelected
                            Text(if (isAll) "Temizle" else "Tümü")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (isTextMode && nonBlankTextPages.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val text = state.selectedCombinedText
                                if (text.isNotBlank()) {
                                    clipboardScope.launch {
                                        safeCopyPlainText(context, clipboard, "PDF metin", text, "PDF Metin Kopyalama")
                                    }
                                    onCopiedTextNotice()
                                }
                            },
                            enabled = selectedTextCount > 0,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pdf_text_copy_all_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kopyala", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onShareExtractedText,
                            enabled = selectedTextCount > 0,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pdf_text_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paylaş", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = saveTxtLauncher,
                                    input = defaultTxtFileName,
                                    source = "PDF Metin TXT Kaydetme",
                                    fallbackMessage = "Metin kaydetme penceresi açılamadı."
                                )
                            },
                            enabled = selectedTextCount > 0 && !state.isSaving,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .testTag("pdf_text_save_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("TXT ($selectedTextCount)", maxLines = 1)
                        }
                    }
                }
            } else if (!isTextMode && state.images.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSaveSelectedToGallery,
                            enabled = selectedImageCount > 0 && !state.isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("pdf_img_save_gallery_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Galeri ($selectedImageCount)")
                        }
                        OutlinedButton(
                            onClick = onShareSelected,
                            enabled = selectedImageCount > 0,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pdf_img_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paylaş")
                        }
                        OutlinedButton(
                            onClick = onShareSelectedAsZip,
                            enabled = selectedImageCount > 0,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .height(48.dp)
                                .testTag("pdf_img_zip_button")
                        ) {
                            Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ZIP")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(2) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.hasSource) {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                availableModes.forEachIndexed { index, mode ->
                                    SegmentedButton(
                                        selected = state.mode == mode,
                                        onClick = { onModeSelect(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = availableModes.size
                                        ),
                                        modifier = Modifier.testTag("pdf_img_mode_${mode.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = mode.label,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = openPdfLauncher,
                                    input = arrayOf("application/pdf"),
                                    source = "PDF Çıkarım Dosya Seçimi",
                                    fallbackMessage = "PDF seçici açılamadı."
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pdf_img_pick_file_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (state.hasSource) "Başka PDF Seç" else "Cihazdan PDF Dosyası Seç")
                        }
                    }
                }

                if (state.isLoading) {
                    item(span = { GridItemSpan(2) }) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                                Text(
                                    text = if (isTextMode) "PDF içindeki metin çıkarılıyor…" else "PDF içindeki görseller çıkarılıyor…",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (isTextMode) {
                    if (!state.isLoading && nonBlankTextPages.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = when {
                                            !state.errorMessage.isNullOrBlank() -> state.errorMessage
                                            state.hasSource ->
                                                "Bu PDF'te doğrudan metin katmanı bulunamadı. Taranmış belgeler için 'Sayfalar' modunu veya YZ OCR aracını kullanın."
                                            else -> "Metnini veya görsellerini ayırmak için bir PDF dosyası seçin."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else if (!state.isLoading) {
                        item(span = { GridItemSpan(2) }) {
                            val totalWords = remember(nonBlankTextPages, state.selectedTextPages) {
                                nonBlankTextPages
                                    .filter { it.pageNumber in state.selectedTextPages }
                                    .sumOf { p -> p.text.split(Regex("\\s+")).count { it.isNotBlank() } }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${nonBlankTextPages.size} metinli sayfa • $selectedTextCount seçili",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$totalWords kelime",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        items(
                            items = nonBlankTextPages,
                            key = { "text_${it.pageNumber}" },
                            span = { GridItemSpan(2) }
                        ) { page ->
                            val isSelected = page.pageNumber in state.selectedTextPages
                            val isExpanded = page.pageNumber in expandedTextPages
                            val words = remember(page.text) {
                                page.text.split(Regex("\\s+")).count { it.isNotBlank() }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleTextPage(page.pageNumber) }
                                    .testTag("pdf_text_page_card_${page.pageNumber}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (isSelected) "Seçildi" else "Seçilmedi",
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Sayfa ${page.pageNumber}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "$words kelime • ${page.text.length} karakter",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                expandedTextPages = if (isExpanded) {
                                                    expandedTextPages - page.pageNumber
                                                } else {
                                                    expandedTextPages + page.pageNumber
                                                }
                                            },
                                            modifier = Modifier.testTag("pdf_text_expand_page_${page.pageNumber}")
                                        ) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (isExpanded) "Daralt" else "Tümünü göster"
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                clipboardScope.launch {
                                                    safeCopyPlainText(context, clipboard, "Sayfa metni", page.text, "PDF Sayfa Metni Kopyalama")
                                                }
                                                onCopiedTextNotice()
                                            },
                                            modifier = Modifier.testTag("pdf_text_copy_page_${page.pageNumber}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Sayfa ${page.pageNumber} metnini kopyala",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = page.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = if (isExpanded) Int.MAX_VALUE else 6,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(end = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (!state.isLoading && state.images.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Collections,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = when {
                                            !state.errorMessage.isNullOrBlank() -> state.errorMessage
                                            state.hasSource && state.mode == PdfImageExtractMode.EMBEDDED_IMAGES ->
                                                "Bu PDF'te ayrı gömülü görsel bulunamadı. Üstten 'Sayfalar' veya 'Metin (.txt)' modunu deneyin."
                                            else -> "Görsellerini veya metnini ayırmak için bir PDF dosyası seçin."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(state.images, key = { it.id }) { img ->
                        val isSelected = img.id in state.selectedIds
                        val sizeText = Formatter.formatFileSize(context, img.sizeBytes)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onToggleSelect(img.id) }
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.85f)
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    AsyncImage(
                                        model = File(img.filePath),
                                        contentDescription = "Sayfa ${img.pageNumber} görseli",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else Color.Black.copy(alpha = 0.45f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Seçildi",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = if (img.isRenderedPage) "Sayfa ${img.pageNumber}" else "S.${img.pageNumber} • Görsel",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${img.width}×${img.height} • $sizeText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
