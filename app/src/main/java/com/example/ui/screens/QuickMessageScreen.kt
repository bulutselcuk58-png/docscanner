package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.scanner.QuickMessageChannel
import com.example.scanner.QuickMessageTone
import com.example.viewmodel.QuickMessageUiState
import kotlinx.coroutines.launch
import com.example.core.safeLaunchActivityResult
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickMessageScreen(
    state: QuickMessageUiState,
    onBack: () -> Unit,
    onSelectGalleryImage: (Uri) -> Unit,
    onChannelChange: (QuickMessageChannel) -> Unit,
    onToneChange: (QuickMessageTone) -> Unit,
    onExtraNoteChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onShare: (subject: String, body: String, asEmail: Boolean) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSelectGalleryImage(uri)
    }

    var editableSubject by remember(state.result) {
        mutableStateOf(state.result?.subject.orEmpty())
    }
    var editableBody by remember(state.result) {
        mutableStateOf(state.result?.messageBody.orEmpty())
    }

    LaunchedEffect(state.result) {
        editableSubject = state.result?.subject.orEmpty()
        editableBody = state.result?.messageBody.orEmpty()
    }

    val hasSource = !state.sourcePreviewPath.isNullOrBlank() || state.extraOcrText.isNotBlank()

    fun copyToClipboard(label: String, text: String) {
        scope.launch {
            safeCopyPlainText(
                context = context,
                clipboard = clipboard,
                label = label,
                text = text,
                source = "Hızlı Mesaj Kopyalama",
                onSuccess = {
                    Toast.makeText(context, "Kopyalandı", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Hızlı Mesaj Özeti",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.documentTitle.isNotBlank()) {
                            Text(
                                text = state.documentTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("quick_message_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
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
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Source preview or gallery picker
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!state.sourcePreviewPath.isNullOrBlank()) {
                                AsyncImage(
                                    model = File(state.sourcePreviewPath),
                                    contentDescription = state.documentTitle.ifBlank { "Kaynak belge" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (hasSource) {
                                        state.documentTitle.ifBlank { "Seçilen Belge" }
                                    } else {
                                        "Belge veya görsel seçin"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "WhatsApp, e-posta veya kısa not olarak paylaşıma hazır Türkçe özet oluşturun.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        safeLaunchActivityResult(
                                            context = context,
                                            launcher = galleryPicker,
                                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            source = "Hızlı Mesaj Görsel Seç"
                                        )
                                    },
                                    modifier = Modifier.testTag("quick_message_pick_gallery_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (hasSource) "Görsel Değiştir" else "Galeriden Seç")
                                }
                            }
                        }
                    }
                }

                // Channel selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Paylaşım Kanalı",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QuickMessageChannel.entries, key = { it.key }) { channel ->
                                val icon = when (channel) {
                                    QuickMessageChannel.WHATSAPP -> Icons.AutoMirrored.Rounded.Chat
                                    QuickMessageChannel.EMAIL -> Icons.Rounded.Email
                                    QuickMessageChannel.SHORT_NOTE -> Icons.Rounded.Sms
                                }
                                FilterChip(
                                    selected = state.channel == channel,
                                    onClick = { onChannelChange(channel) },
                                    leadingIcon = {
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    label = { Text(channel.label) },
                                    modifier = Modifier.testTag("quick_message_channel_${channel.key.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Tone selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Üslup / Ton",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QuickMessageTone.entries, key = { it.key }) { tone ->
                                FilterChip(
                                    selected = state.tone == tone,
                                    onClick = { onToneChange(tone) },
                                    label = { Text(tone.label) },
                                    modifier = Modifier.testTag("quick_message_tone_${tone.key.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Optional extra note
                item {
                    OutlinedTextField(
                        value = state.extraNote,
                        onValueChange = onExtraNoteChange,
                        label = { Text("Ek not veya vurgu (isteğe bağlı)") },
                        placeholder = { Text("Örn. Cuma gününe kadar ödeme hatırlatması ekle") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_message_extra_note_input")
                    )
                }

                // Generate button
                item {
                    Button(
                        onClick = onGenerate,
                        enabled = !state.isLoading && (hasSource || state.extraNote.isNotBlank()),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("quick_message_generate_button")
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Mesaj hazırlanıyor…", fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(
                                imageVector = if (state.result == null) Icons.Rounded.AutoAwesome else Icons.Rounded.Refresh,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.result == null) "Mesaj Oluştur" else "Yeniden Oluştur",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Error card
                state.errorMessage?.let { err ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                // Generated message card
                if (state.result != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Hazır ${state.result.channel.label} Özeti",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = state.result.tone.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (state.result.channel == QuickMessageChannel.EMAIL || editableSubject.isNotBlank()) {
                                    OutlinedTextField(
                                        value = editableSubject,
                                        onValueChange = { editableSubject = it },
                                        label = { Text("Konu") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quick_message_subject_input")
                                    )
                                }

                                OutlinedTextField(
                                    value = editableBody,
                                    onValueChange = { editableBody = it },
                                    label = { Text("Mesaj Metni") },
                                    minLines = 6,
                                    maxLines = 16,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_message_body_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val full = if (editableSubject.isNotBlank()) {
                                                "Konu: $editableSubject\n\n$editableBody"
                                            } else {
                                                editableBody
                                            }
                                            copyToClipboard("Mesaj Özeti", full)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_message_copy_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Kopyala")
                                    }

                                    Button(
                                        onClick = {
                                            onShare(
                                                editableSubject,
                                                editableBody,
                                                state.result.channel == QuickMessageChannel.EMAIL
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (state.result.channel == QuickMessageChannel.EMAIL) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_message_share_button")
                                    ) {
                                        Icon(
                                            imageVector = if (state.result.channel == QuickMessageChannel.EMAIL) {
                                                Icons.AutoMirrored.Rounded.Send
                                            } else {
                                                Icons.Rounded.Share
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (state.result.channel == QuickMessageChannel.EMAIL) "E-posta" else "Paylaş"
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
}
