package com.example.ui.screens

import android.content.ClipData
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.scanner.AiLabeledValue
import com.example.ui.components.filterLabeledEntitiesTurkish
import com.example.ui.components.filterTextEntitiesTurkish
import com.example.viewmodel.KeyEntitiesUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KeyEntitiesScreen(
    state: KeyEntitiesUiState,
    onBack: () -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onRerun: () -> Unit,
    onBuildExportText: () -> String,
    onShareTxt: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    var entitySearchQuery by remember { mutableStateOf("") }
    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickImageUri(uri)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Önemli Bilgileri Çıkar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.documentTitle.ifBlank { "Kişi, kurum, tarih ve tutarlar" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("key_entities_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (state.result != null) {
                        IconButton(
                            onClick = {
                                val text = onBuildExportText()
                                if (text.isNotBlank()) {
                                    clipboardScope.launch {
                                        safeCopyPlainText(context, clipboard, "Anahtar bilgiler", text, "Anahtar Bilgi Kopyalama")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("key_entities_copy_all_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Tümünü kopyala")
                        }
                        IconButton(
                            onClick = onShareTxt,
                            modifier = Modifier.testTag("key_entities_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Paylaş")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                if (state.sourcePreviewPath.isNullOrBlank() && state.extraOcrText.isBlank() && !state.isLoading && state.result == null) {
                    item(key = "entities_empty") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ManageSearch,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Text(
                                    text = "Anahtar Bilgileri Otomatik Ayıklayın",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Belge içindeki tüm kişi adlarını, kurumları, önemli tarihleri, tutarları, IBAN ve referans numaralarını tek dokunuşla kopyalanabilir kartlara dönüştürün.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        safeLaunchActivityResult(
                                            context = context,
                                            launcher = galleryPicker,
                                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            source = "Varlık Çıkarma Görsel Seç"
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("key_entities_pick_gallery")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Galeriden Belge Seç")
                                }
                            }
                        }
                    }
                } else {
                    if (!state.sourcePreviewPath.isNullOrBlank()) {
                        item(key = "entities_preview") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncImage(
                                        model = File(state.sourcePreviewPath),
                                        contentDescription = "Belge önizleme",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 50.dp, height = 64.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.documentTitle.ifBlank { "Seçili Belge" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Herhangi bir değere dokunarak panoya kopyalayın",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            safeLaunchActivityResult(
                                                context = context,
                                                launcher = galleryPicker,
                                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                source = "Varlık Çıkarma Görsel Değiştir"
                                            )
                                        },
                                        modifier = Modifier.testTag("key_entities_change_image")
                                    ) {
                                        Text("Değiştir")
                                    }
                                }
                            }
                        }
                    }

                    if (state.isLoading) {
                        item(key = "entities_loading") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                    Column {
                                        Text("Önemli bilgiler çıkarılıyor…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text("Kişi, kurum, tarih, tutar ve numaralar taranıyor", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    if (!state.isLoading && state.errorMessage != null) {
                        item(key = "entities_error") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(state.errorMessage, color = MaterialTheme.colorScheme.onErrorContainer)
                                    Button(onClick = onRerun, modifier = Modifier.testTag("key_entities_retry_button")) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tekrar Dene")
                                    }
                                }
                            }
                        }
                    }

                    val res = state.result
                    if (!state.isLoading && res != null) {
                        val filteredAmounts = filterLabeledEntitiesTurkish(res.amounts, entitySearchQuery)
                        val filteredDates = filterLabeledEntitiesTurkish(res.dates, entitySearchQuery)
                        val filteredPeople = filterTextEntitiesTurkish(res.people, entitySearchQuery)
                        val filteredOrgs = filterTextEntitiesTurkish(res.organizations, entitySearchQuery)
                        val filteredIds = filterLabeledEntitiesTurkish(res.identifiers, entitySearchQuery)
                        val filteredLocations = filterTextEntitiesTurkish(res.locations, entitySearchQuery)
                        val totalMatches = filteredAmounts.size + filteredDates.size + filteredPeople.size +
                            filteredOrgs.size + filteredIds.size + filteredLocations.size
                        val totalAll = res.amounts.size + res.dates.size + res.people.size +
                            res.organizations.size + res.identifiers.size + res.locations.size

                        if (totalAll > 0) {
                            item(key = "entities_search_bar") {
                                OutlinedTextField(
                                    value = entitySearchQuery,
                                    onValueChange = { entitySearchQuery = it },
                                    placeholder = { Text("Kişi, kurum, tutar veya IBAN ara...") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (entitySearchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { entitySearchQuery = "" },
                                                modifier = Modifier.testTag("key_entities_search_clear_button")
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                            }
                                        }
                                    },
                                    supportingText = if (entitySearchQuery.isNotBlank()) {
                                        { Text("$totalMatches / $totalAll sonuç") }
                                    } else null,
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("key_entities_search_input")
                                )
                            }
                        }

                        if (entitySearchQuery.isNotBlank() && totalMatches == 0) {
                            item(key = "entities_no_match") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Aramayla eşleşen bilgi bulunamadı.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }

                        if (filteredAmounts.isNotEmpty()) {
                            item(key = "entities_amounts") {
                                LabeledEntityCard(
                                    title = "Tutarlar",
                                    icon = Icons.Rounded.Payments,
                                    tint = MaterialTheme.colorScheme.primary,
                                    items = filteredAmounts,
                                    onCopy = { value ->
                                        clipboardScope.launch {
                                            safeCopyPlainText(context, clipboard, "Bilgi", value, "Anahtar Bilgi Alan Kopyalama")
                                        }
                                    }
                                )
                            }
                        }
                        if (filteredDates.isNotEmpty()) {
                            item(key = "entities_dates") {
                                LabeledEntityCard(
                                    title = "Tarihler",
                                    icon = Icons.Rounded.CalendarMonth,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    items = filteredDates,
                                    onCopy = { value ->
                                        clipboardScope.launch {
                                            safeCopyPlainText(context, clipboard, "Bilgi", value, "Anahtar Bilgi Alan Kopyalama")
                                        }
                                    }
                                )
                            }
                        }
                        if (filteredPeople.isNotEmpty()) {
                            item(key = "entities_people") {
                                ChipEntityCard(
                                    title = "Kişiler",
                                    icon = Icons.Rounded.Person,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    items = filteredPeople,
                                    onCopy = { value ->
                                        clipboardScope.launch {
                                            safeCopyPlainText(context, clipboard, "Bilgi", value, "Anahtar Bilgi Alan Kopyalama")
                                        }
                                    }
                                )
                            }
                        }
                        if (filteredOrgs.isNotEmpty()) {
                            item(key = "entities_orgs") {
                                ChipEntityCard(
                                    title = "Kurumlar & Firmalar",
                                    icon = Icons.Rounded.Business,
                                    tint = MaterialTheme.colorScheme.primary,
                                    items = filteredOrgs,
                                    onCopy = { value ->
                                        clipboardScope.launch {
                                            safeCopyPlainText(context, clipboard, "Bilgi", value, "Anahtar Bilgi Alan Kopyalama")
                                        }
                                    }
                                )
                            }
                        }
                        if (filteredIds.isNotEmpty()) {
                            item(key = "entities_ids") {
                                LabeledEntityCard(
                                    title = "Numara, IBAN & İletişim",
                                    icon = Icons.Rounded.Badge,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    items = filteredIds,
                                    onCopy = { value ->
                                        clipboardScope.launch {
                                            safeCopyPlainText(context, clipboard, "Bilgi", value, "Anahtar Bilgi Alan Kopyalama")
                                        }
                                    }
                                )
                            }
                        }
                        if (filteredLocations.isNotEmpty()) {
                            item(key = "entities_locations") {
                                ChipEntityCard(
                                    title = "Adres & Konum",
                                    icon = Icons.Rounded.LocationOn,
                                    tint = MaterialTheme.colorScheme.error,
                                    items = filteredLocations,
                                    onCopy = { value ->
                                        clipboardScope.launch {
                                            safeCopyPlainText(context, clipboard, "Bilgi", value, "Anahtar Bilgi Alan Kopyalama")
                                        }
                                    }
                                )
                            }
                        }
                        item(key = "entities_actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onRerun,
                                    modifier = Modifier.weight(1f).testTag("key_entities_rerun_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Yeniden Tara")
                                }
                                Button(
                                    onClick = onShareTxt,
                                    modifier = Modifier.weight(1f).testTag("key_entities_share_bottom")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Paylaş (.txt)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledEntityCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    items: List<AiLabeledValue>,
    onCopy: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (item.context.isNotBlank()) {
                            Text(
                                text = item.context,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = { onCopy(item.value) }) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Kopyala",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipEntityCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    items: List<String>,
    onCopy: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items.forEach { value ->
                    AssistChip(
                        onClick = { onCopy(value) },
                        label = { Text(value, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                }
            }
        }
    }
}
