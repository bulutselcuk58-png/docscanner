package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun FilesBatchDeleteConfirmDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seçili belgeleri sil?") },
        text = { Text("$selectedCount belge çöp kutusuna taşınacak. İsterseniz daha sonra geri yükleyebilirsiniz.") },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("files_batch_delete_confirm_button")
            ) {
                Text("Sil", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
internal fun FilesBatchStatusDialog(
    selectedCount: Int,
    onSelectStatus: (DocumentWorkflowStatus) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Toplu Durum Ata") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "$selectedCount seçili belge için durum etiketi seçin:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                DocumentWorkflowStatus.entries.forEach { st ->
                    val stColor = Color(st.colorArgb)
                    Surface(
                        onClick = { onSelectStatus(st) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_status_${st.key.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(stColor)
                            )
                            Text(
                                text = if (st == DocumentWorkflowStatus.NONE) "Durumu Kaldır (Yok)" else st.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@Composable
internal fun FilesBatchCategoryDialog(
    selectedCount: Int,
    onSelectCategory: (DocumentCategory) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Toplu Kategori Ata") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "$selectedCount seçili belge için yeni kategori seçin:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                DocumentCategory.selectableCategories.forEach { cat ->
                    Surface(
                        onClick = { onSelectCategory(cat) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_cat_${cat.key.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Category,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(cat.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@Composable
internal fun FilesBatchTagsDialog(
    chosenDocs: List<DocumentWithPages>,
    availableTags: List<String>,
    isAutoTagging: Boolean,
    onSmartAutoTag: (List<DocumentWithPages>) -> Unit,
    onApplyTags: (List<String>, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var tagsInput by remember { mutableStateOf("") }
    var replaceExisting by remember { mutableStateOf(false) }
    val smartSuggestedTags = remember(chosenDocs) {
        val tr = Locale.forLanguageTag("tr-TR")
        val combined = chosenDocs.joinToString(" ") {
            "${it.document.title} ${DocumentCategory.fromKey(it.document.categoryKey).label} ${it.document.extractedText.take(400)}"
        }.lowercase(tr)
        val yearStr = SimpleDateFormat("yyyy", Locale.US).format(Date())
        buildList {
            if (listOf("fatura", "fiş", "fis", "kdv", "tutar", "toplam").any { it in combined }) add("Fatura")
            if (listOf("vergi", "beyanname", "kdv", "stopaj", "maliye").any { it in combined }) add("Vergi")
            if (listOf("sözleşme", "sozlesme", "kira", "protokol", "taahhüt").any { it in combined }) add("Sözleşme")
            if (listOf("garanti", "servis", "bakım", "bakim").any { it in combined }) add("Garanti")
            if (listOf("kimlik", "pasaport", "ehliyet", "nüfus").any { it in combined }) add("Kimlik")
            if (listOf("imza", "kaşe", "kase", "onay").any { it in combined }) add("İmzalı")
            if (listOf("sağlık", "saglik", "rapor", "reçete", "recete", "hastane").any { it in combined }) add("Sağlık")
            if (listOf("iban", "dekont", "havale", "eft", "banka").any { it in combined }) add("Banka")
            if (listOf("acil", "son gün", "son tarih", "vade").any { it in combined }) add("Acil")
            add(yearStr)
            add("Arşiv")
        }.distinct().take(8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Akıllı & Toplu Etiket Ata") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${chosenDocs.size} seçili belge için etiket yazın veya akıllı önerilere dokunun:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    placeholder = { Text("Örn. Ödendi, 2026, Vergi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_tags_input")
                )
                if (smartSuggestedTags.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Akıllı Öneriler",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        val current = tagsInput.split(",")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                            .toMutableList()
                                        smartSuggestedTags.take(3).forEach { s ->
                                            if (current.none { it.equals(s, ignoreCase = true) }) current.add(s)
                                        }
                                        tagsInput = current.joinToString(", ")
                                    },
                                    modifier = Modifier.testTag("batch_tags_add_top_smart")
                                ) {
                                    Text("İlk 3'ü Ekle", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(
                                    onClick = { onSmartAutoTag(chosenDocs) },
                                    enabled = !isAutoTagging,
                                    modifier = Modifier.testTag("batch_tags_ai_auto_button")
                                ) {
                                    Text("YZ Oto-Etiketle", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(smartSuggestedTags) { tag ->
                                val selected = tagsInput.split(",").map { it.trim() }.any { it.equals(tag, ignoreCase = true) }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val current = tagsInput.split(",")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                            .toMutableList()
                                        val existingIdx = current.indexOfFirst { it.equals(tag, ignoreCase = true) }
                                        if (existingIdx >= 0) current.removeAt(existingIdx) else current.add(tag)
                                        tagsInput = current.joinToString(", ")
                                    },
                                    label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
                if (availableTags.isNotEmpty()) {
                    Text(
                        text = "Mevcut Etiketler",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableTags) { tag ->
                            FilterChip(
                                selected = tagsInput.split(",").map { it.trim() }.contains(tag),
                                onClick = {
                                    val current = tagsInput.split(",")
                                        .map { it.trim() }
                                        .filter { it.isNotEmpty() }
                                        .toMutableList()
                                    if (tag in current) current.remove(tag) else current.add(tag)
                                    tagsInput = current.joinToString(", ")
                                },
                                label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mevcut etiketlerin üzerine yaz",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = replaceExisting,
                        onCheckedChange = { replaceExisting = it },
                        modifier = Modifier.testTag("batch_tags_replace_switch")
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onApplyTags(parsed, replaceExisting)
                },
                modifier = Modifier.testTag("batch_tags_save_button")
            ) { Text("Uygula") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
