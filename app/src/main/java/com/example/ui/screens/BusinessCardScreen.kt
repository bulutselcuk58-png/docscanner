package com.example.ui.screens

import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import android.net.Uri
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.scanner.AiBusinessCardData
import com.example.viewmodel.BusinessCardUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessCardScreen(
    state: BusinessCardUiState,
    onBack: () -> Unit,
    onPickImageUri: (android.net.Uri) -> Unit,
    onUpdateDraft: (AiBusinessCardData) -> Unit,
    onShareVcf: (AiBusinessCardData) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickImageUri(uri)
    }

    val draft = state.data

    BackHandler { onBack() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Kartvizit Tara",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tek dokunuşla rehbere ekle veya vCard paylaş",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("business_card_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val previewPath = state.sourcePreviewPath
                    if (!previewPath.isNullOrBlank()) {
                        AsyncImage(
                            model = File(previewPath),
                            contentDescription = "Kartvizit görseli",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Kartvizit görseli seçin",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Yapay zeka ad, telefon, e-posta ve şirketi ayırır",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            pickMediaLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !state.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("business_card_pick_image")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (previewPath == null) "Galeriden Kartvizit Seç" else "Farklı Kartvizit Seç"
                        )
                    }
                }
            }

            // Quick contact shortcuts: Ara, E-posta, WhatsApp, Harita
            val primaryPhone = draft.phone.ifBlank { draft.secondaryPhone }.trim()
            val cleanEmail = draft.email.trim()
            val cleanAddress = draft.address.trim()
            if (primaryPhone.isNotBlank() || cleanEmail.isNotBlank() || cleanAddress.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickContactActionButton(
                        label = "Ara",
                        icon = Icons.Rounded.Call,
                        enabled = primaryPhone.isNotBlank(),
                        onClick = {
                            try {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(primaryPhone)}"))
                                context.startActivity(dialIntent)
                            } catch (_: Exception) {
                                onNotify("Arama uygulaması açılamadı.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("business_card_quick_call")
                    )
                    QuickContactActionButton(
                        label = "E-posta",
                        icon = Icons.Rounded.Email,
                        enabled = cleanEmail.isNotBlank(),
                        onClick = {
                            try {
                                val mailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(cleanEmail)}"))
                                context.startActivity(mailIntent)
                            } catch (_: Exception) {
                                onNotify("E-posta uygulaması açılamadı.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("business_card_quick_email")
                    )
                    QuickContactActionButton(
                        label = "WhatsApp",
                        icon = Icons.Rounded.Chat,
                        enabled = primaryPhone.isNotBlank(),
                        onClick = {
                            val digits = primaryPhone.filter { it.isDigit() }
                            val waNumber = when {
                                digits.startsWith("00") -> digits.drop(2)
                                digits.startsWith("90") && digits.length >= 12 -> digits
                                digits.startsWith("0") && digits.length == 11 -> "9$digits"
                                digits.length == 10 && digits.startsWith("5") -> "90$digits"
                                else -> digits
                            }
                            try {
                                val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNumber"))
                                context.startActivity(waIntent)
                            } catch (_: Exception) {
                                onNotify("WhatsApp açılamadı.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("business_card_quick_whatsapp")
                    )
                    QuickContactActionButton(
                        label = "Harita",
                        icon = Icons.Rounded.Map,
                        enabled = cleanAddress.isNotBlank(),
                        onClick = {
                            try {
                                val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(cleanAddress)}"))
                                context.startActivity(geoIntent)
                            } catch (_: Exception) {
                                onNotify("Harita uygulaması açılamadı.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("business_card_quick_map")
                    )
                }
            }

            if (state.isLoading) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Column {
                            Text(
                                text = "Kartvizit analiz ediliyor…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Kişi ve iletişim bilgileri çıkarılıyor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Çıkarılan Kişi Bilgileri",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedTextField(
                        value = draft.fullName,
                        onValueChange = { onUpdateDraft(draft.copy(fullName = it)) },
                        label = { Text("Ad Soyad") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_input_name")
                    )
                    OutlinedTextField(
                        value = draft.company,
                        onValueChange = { onUpdateDraft(draft.copy(company = it)) },
                        label = { Text("Şirket / Kurum") },
                        leadingIcon = { Icon(Icons.Rounded.Business, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.jobTitle,
                        onValueChange = { onUpdateDraft(draft.copy(jobTitle = it)) },
                        label = { Text("Ünvan") },
                        leadingIcon = { Icon(Icons.Rounded.Work, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.phone,
                        onValueChange = { onUpdateDraft(draft.copy(phone = it)) },
                        label = { Text("Telefon") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_input_phone")
                    )
                    OutlinedTextField(
                        value = draft.secondaryPhone,
                        onValueChange = { onUpdateDraft(draft.copy(secondaryPhone = it)) },
                        label = { Text("İkinci Telefon / İş") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.email,
                        onValueChange = { onUpdateDraft(draft.copy(email = it)) },
                        label = { Text("E-posta") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_input_email")
                    )
                    OutlinedTextField(
                        value = draft.website,
                        onValueChange = { onUpdateDraft(draft.copy(website = it)) },
                        label = { Text("Web Sitesi") },
                        leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.address,
                        onValueChange = { onUpdateDraft(draft.copy(address = it)) },
                        label = { Text("Adres") },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onShareVcf(draft) },
                    enabled = draft.hasAnyContent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("business_card_share_vcf")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("vCard Paylaş")
                }

                Button(
                    onClick = {
                        try {
                            val insertIntent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                                type = ContactsContract.RawContacts.CONTENT_TYPE
                                if (draft.fullName.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.NAME, draft.fullName)
                                }
                                if (draft.company.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.COMPANY, draft.company)
                                }
                                if (draft.jobTitle.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.JOB_TITLE, draft.jobTitle)
                                }
                                if (draft.phone.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.PHONE, draft.phone)
                                    putExtra(
                                        ContactsContract.Intents.Insert.PHONE_TYPE,
                                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                                    )
                                }
                                if (draft.secondaryPhone.isNotBlank()) {
                                    putExtra(
                                        ContactsContract.Intents.Insert.SECONDARY_PHONE,
                                        draft.secondaryPhone
                                    )
                                    putExtra(
                                        ContactsContract.Intents.Insert.SECONDARY_PHONE_TYPE,
                                        ContactsContract.CommonDataKinds.Phone.TYPE_WORK
                                    )
                                }
                                if (draft.email.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.EMAIL, draft.email)
                                    putExtra(
                                        ContactsContract.Intents.Insert.EMAIL_TYPE,
                                        ContactsContract.CommonDataKinds.Email.TYPE_WORK
                                    )
                                }
                                if (draft.address.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.POSTAL, draft.address)
                                }
                                if (draft.website.isNotBlank()) {
                                    putExtra(
                                        ContactsContract.Intents.Insert.NOTES,
                                        "Web: ${draft.website}"
                                    )
                                }
                            }
                            context.startActivity(insertIntent)
                        } catch (_: Exception) {
                            onNotify("Cihazda rehber uygulaması açılamadı.")
                        }
                    },
                    enabled = draft.hasAnyContent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("business_card_add_contact")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContactPhone,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rehbere Ekle")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickContactActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                maxLines = 1
            )
        }
    }
}

