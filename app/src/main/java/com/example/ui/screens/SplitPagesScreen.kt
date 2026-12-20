package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.security.VaultSecurityManager
import com.example.ui.components.SecureScreenEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Parses a human-friendly 1-based page range string such as "1-3, 5" into 0-based page indices.
 */
private fun parsePageRangeInput(input: String, pageCount: Int): Set<Int> {
    if (input.isBlank() || pageCount <= 0) return emptySet()
    val result = mutableSetOf<Int>()
    val tokens = input.split(',', ';', ' ').map { it.trim() }.filter { it.isNotBlank() }
    for (token in tokens) {
        if ('-' in token) {
            val parts = token.split('-').mapNotNull { it.trim().toIntOrNull() }
            if (parts.size == 2) {
                val start = parts[0].coerceIn(1, pageCount)
                val end = parts[1].coerceIn(1, pageCount)
                val lo = minOf(start, end)
                val hi = maxOf(start, end)
                for (p in lo..hi) result.add(p - 1)
            }
        } else {
            val num = token.toIntOrNull()
            if (num != null && num in 1..pageCount) {
                result.add(num - 1)
            }
        }
    }
    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitPagesScreen(
    docWithPages: DocumentWithPages,
    onCreateNewDocument: (selectedPageIds: List<Long>, newTitle: String) -> Unit,
    onExportSelectedPdf: (selectedPageIds: List<Long>, exportTitle: String) -> Unit,
    onBack: () -> Unit
) {
    SecureScreenEffect(enabled = docWithPages.document.isLocked)
    BackHandler { onBack() }

    val context = LocalContext.current
    val pages = remember(docWithPages.sortedPages) { docWithPages.sortedPages }
    var selectedIndices by remember(pages.size) { mutableStateOf(setOf<Int>()) }
    var rangeText by remember { mutableStateOf("") }
    var outputTitle by remember(docWithPages.document.title) {
        mutableStateOf("${docWithPages.document.title} (Bölünmüş)")
    }
    var isProcessing by remember { mutableStateOf(false) }

    val orderedSelectedIds = remember(selectedIndices, pages) {
        selectedIndices.sorted().mapNotNull { idx -> pages.getOrNull(idx)?.id }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("split_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "PDF Sayfa Böl / Ayır",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${docWithPages.document.title} • ${pages.size} sayfa",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (orderedSelectedIds.isEmpty()) {
                            "Ayırmak için en az 1 sayfa seçin"
                        } else {
                            "${orderedSelectedIds.size} / ${pages.size} sayfa seçildi"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (orderedSelectedIds.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (orderedSelectedIds.isNotEmpty() && !isProcessing) {
                                    isProcessing = true
                                    onExportSelectedPdf(
                                        orderedSelectedIds,
                                        outputTitle.ifBlank { "${docWithPages.document.title}_secili" }
                                    )
                                    isProcessing = false
                                }
                            },
                            enabled = orderedSelectedIds.isNotEmpty() && !isProcessing,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("split_export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF Paylaş", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                if (orderedSelectedIds.isNotEmpty() && !isProcessing) {
                                    isProcessing = true
                                    onCreateNewDocument(
                                        orderedSelectedIds,
                                        outputTitle.ifBlank { "${docWithPages.document.title} (Bölünmüş)" }
                                    )
                                }
                            },
                            enabled = orderedSelectedIds.isNotEmpty() && !isProcessing,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("split_create_doc_button")
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Yeni Belge", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Controls: output name, range input, quick select pills
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = outputTitle,
                        onValueChange = { outputTitle = it },
                        label = { Text("Yeni Belge / PDF Adı") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("split_title_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = rangeText,
                            onValueChange = {
                                rangeText = it
                                val parsed = parsePageRangeInput(it, pages.size)
                                if (it.isNotBlank()) {
                                    selectedIndices = parsed
                                }
                            },
                            label = { Text("Sayfa Aralığı (ör. 1-3, 5)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("split_range_input")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedIndices.size == pages.size && pages.isNotEmpty(),
                            onClick = {
                                selectedIndices = pages.indices.toSet()
                                rangeText = if (pages.isNotEmpty()) "1-${pages.size}" else ""
                            },
                            label = { Text("Tümü") },
                            modifier = Modifier.testTag("split_select_all")
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                selectedIndices = pages.indices.filter { it % 2 == 0 }.toSet()
                                rangeText = selectedIndices.sorted().joinToString(", ") { (it + 1).toString() }
                            },
                            label = { Text("Tek Sayfalar") },
                            modifier = Modifier.testTag("split_select_odd")
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                selectedIndices = pages.indices.filter { it % 2 == 1 }.toSet()
                                rangeText = selectedIndices.sorted().joinToString(", ") { (it + 1).toString() }
                            },
                            label = { Text("Çift Sayfalar") },
                            modifier = Modifier.testTag("split_select_even")
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                selectedIndices = emptySet()
                                rangeText = ""
                            },
                            label = { Text("Temizle") },
                            modifier = Modifier.testTag("split_select_clear")
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
                    val isSelected = index in selectedIndices
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        label = "split_border"
                    )
                    val previewPath by produceState<String?>(initialValue = null, page.processedPath) {
                        value = withContext(Dispatchers.IO) {
                            VaultSecurityManager.resolveReadablePath(context, page.processedPath)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(if (isSelected) 2.5.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIndices = if (isSelected) {
                                    selectedIndices - index
                                } else {
                                    selectedIndices + index
                                }
                                rangeText = selectedIndices.sorted().joinToString(", ") { (it + 1).toString() }
                            }
                            .testTag("split_page_card_${index + 1}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                        ) {
                            if (previewPath != null) {
                                AsyncImage(
                                    model = File(previewPath!!),
                                    contentDescription = "Sayfa ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                }
                            }

                            // Selection check indicator
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (isSelected) "Seçildi" else "Seçilmedi",
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Page number badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
