package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.core.safeCopyPlainText
import com.example.core.safeSharePlainText
import com.example.core.safeStartActivity
import com.example.scanner.SavedContactRecord
import com.example.ui.components.ContactQuickFilter
import com.example.ui.components.ContactSortOption
import com.example.ui.components.filterAndSortContacts
import com.example.ui.components.formatContactsDirectorySummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsDirectoryScreen(
    contacts: List<SavedContactRecord>,
    followUpDraft: String,
    isDraftingFollowUp: Boolean,
    onAddContact: (SavedContactRecord) -> Unit,
    onDeleteContact: (String) -> Unit,
    onDraftFollowUp: (SavedContactRecord) -> Unit,
    onClearFollowUpDraft: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var quickFilter by remember { mutableStateOf(ContactQuickFilter.ALL) }
    var sortOption by remember { mutableStateOf(ContactSortOption.NEWEST) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var activeFollowUpContact by remember { mutableStateOf<SavedContactRecord?>(null) }

    val hasActiveFilters = searchQuery.isNotBlank() || quickFilter != ContactQuickFilter.ALL
    val filtered = remember(contacts, searchQuery, quickFilter, sortOption) {
        filterAndSortContacts(contacts, searchQuery, quickFilter, sortOption)
    }
    val directorySummaryText = remember(filtered) {
        formatContactsDirectorySummary(filtered)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Kartvizit Rehberi", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("contacts_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onExportPdf,
                        enabled = contacts.isNotEmpty(),
                        modifier = Modifier.testTag("contacts_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "PDF dışa aktar")
                    }
                    IconButton(
                        onClick = onExportCsv,
                        enabled = contacts.isNotEmpty(),
                        modifier = Modifier.testTag("contacts_export_csv_button")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = "CSV dışa aktar")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("contacts_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Yeni kişi ekle")
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Ad, şirket, telefon veya e-posta ara...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("contacts_search_clear")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contacts_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ContactQuickFilter.entries) { f ->
                            FilterChip(
                                selected = quickFilter == f,
                                onClick = { quickFilter = f },
                                label = { Text(f.label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("contacts_filter_${f.name.lowercase()}")
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ContactSortOption.entries) { option ->
                            FilterChip(
                                selected = sortOption == option,
                                onClick = { sortOption = option },
                                label = { Text("Sırala: ${option.label}") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("contacts_sort_${option.name.lowercase()}")
                            )
                        }
                    }

                    if (filtered.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${filtered.size}/${contacts.size} kişi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    clipboardScope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Kartvizit Rehberi",
                                            text = directorySummaryText,
                                            source = "Rehber Özeti Kopyalama",
                                            onSuccess = {
                                                Toast.makeText(context, "Rehber özeti kopyalandı", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("contacts_copy_summary_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Kopyala")
                            }
                            OutlinedButton(
                                onClick = {
                                    safeSharePlainText(
                                        context = context,
                                        subject = "docscanner Kartvizit Rehberi",
                                        text = directorySummaryText,
                                        chooserTitle = "Rehber Özetini Paylaş",
                                        source = "Rehber Özeti Paylaşımı"
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("contacts_share_summary_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Paylaş")
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ContactPhone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (contacts.isEmpty()) "Rehberinizde henüz kayıtlı kişi yok." else "Aramaya veya filtreye uygun kişi bulunamadı.",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (contacts.isEmpty()) {
                                    "Sağ alttaki + düğmesiyle kişi ekleyebilir veya YZ ile kibar takip mesajı taslağı oluşturabilirsiniz."
                                } else {
                                    "Filtreleri temizleyerek tüm kayıtları görebilirsiniz."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (hasActiveFilters) {
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        quickFilter = ContactQuickFilter.ALL
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("contacts_reset_filters_button")
                                ) {
                                    Text("Filtreleri temizle")
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { contact ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_card_${contact.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subtitle = listOfNotNull(
                                        contact.role.takeIf { it.isNotBlank() },
                                        contact.company.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (subtitle.isNotBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { pendingDeleteId = contact.id },
                                    modifier = Modifier.testTag("contact_delete_${contact.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Kişiyi sil",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            if (contact.phone.isNotBlank()) {
                                Text("Tel: ${contact.phone}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (contact.email.isNotBlank()) {
                                Text("E-posta: ${contact.email}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (contact.address.isNotBlank()) {
                                Text(contact.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (contact.notes.isNotBlank()) {
                                Text(contact.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (contact.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            safeStartActivity(
                                                context = context,
                                                intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}")),
                                                source = "Rehber Arama",
                                                fallbackMessage = "Arama uygulaması açılamadı."
                                            )
                                        },
                                        modifier = Modifier.testTag("contact_call_${contact.id}")
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = "Ara")
                                    }
                                }
                                if (contact.email.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            safeStartActivity(
                                                context = context,
                                                intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${contact.email}")),
                                                source = "Rehber E-posta",
                                                fallbackMessage = "E-posta uygulaması açılamadı."
                                            )
                                        },
                                        modifier = Modifier.testTag("contact_email_${contact.id}")
                                    ) {
                                        Icon(Icons.Rounded.Email, contentDescription = "E-posta gönder")
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val summary = listOfNotNull(
                                            contact.fullName,
                                            contact.company.takeIf { it.isNotBlank() },
                                            contact.phone.takeIf { it.isNotBlank() },
                                            contact.email.takeIf { it.isNotBlank() }
                                        ).joinToString(" | ")
                                        clipboardScope.launch {
                                            safeCopyPlainText(context, clipboard, "Kişi bilgisi", summary, "Rehber Kişi Kopyalama")
                                        }
                                    },
                                    modifier = Modifier.testTag("contact_copy_${contact.id}")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Kopyala")
                                }
                                TextButton(
                                    onClick = {
                                        activeFollowUpContact = contact
                                        onDraftFollowUp(contact)
                                    },
                                    modifier = Modifier.testTag("contact_followup_${contact.id}")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Takip Mesajı")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddContactDialog(
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddContact(it)
                showAddDialog = false
            }
        )
    }

    activeFollowUpContact?.let { contact ->
        AlertDialog(
            onDismissRequest = {
                activeFollowUpContact = null
                onClearFollowUpDraft()
            },
            title = { Text("YZ Takip Mesajı — ${contact.fullName}") },
            text = {
                if (isDraftingFollowUp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Profesyonel takip mesajı hazırlanıyor...")
                    }
                } else {
                    Text(
                        text = followUpDraft.ifBlank { "Taslak oluşturulamadı. Lütfen tekrar deneyin." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = followUpDraft.isNotBlank() && !isDraftingFollowUp,
                    onClick = {
                        safeSharePlainText(
                            context = context,
                            subject = "",
                            text = followUpDraft,
                            chooserTitle = "Takip Mesajını Paylaş",
                            source = "Rehber Takip Paylaşım"
                        )
                    },
                    modifier = Modifier.testTag("contacts_share_followup_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paylaş")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (followUpDraft.isNotBlank() && !isDraftingFollowUp) {
                        TextButton(
                            onClick = {
                                clipboardScope.launch {
                                    safeCopyPlainText(context, clipboard, "Takip mesajı", followUpDraft, "Rehber Takip Mesajı Kopyalama")
                                }
                            }
                        ) {
                            Text("Kopyala")
                        }
                    }
                    TextButton(
                        onClick = {
                            activeFollowUpContact = null
                            onClearFollowUpDraft()
                        }
                    ) {
                        Text("Kapat")
                    }
                }
            }
        )
    }

    pendingDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Kişiyi Sil") },
            text = { Text("Bu kişiyi rehberden silmek istediğinize emin misiniz?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteContact(idToDelete)
                        pendingDeleteId = null
                    },
                    modifier = Modifier.testTag("contacts_confirm_delete_button")
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun AddContactDialog(
    onDismiss: () -> Unit,
    onSave: (SavedContactRecord) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Kişi Ekle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Ad Soyad *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contacts_dialog_name_input")
                )
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Şirket / Kurum") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Unvan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-posta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Adres") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Not") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = fullName.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(
                            SavedContactRecord(
                                fullName = trimmed,
                                company = company.trim(),
                                role = role.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                address = address.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                enabled = fullName.isNotBlank(),
                modifier = Modifier.testTag("contacts_dialog_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
