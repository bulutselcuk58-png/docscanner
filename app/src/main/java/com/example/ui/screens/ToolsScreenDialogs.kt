package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.DocumentWithPages

@Composable
internal fun ToolsMergePdfDialog(
    allDocuments: List<DocumentWithPages>,
    onConfirm: (List<DocumentWithPages>, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var title by remember { mutableStateOf("Birleştirilmiş PDF") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("PDF Birleştir") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (allDocuments.size < 2) {
                    Text("Birleştirme için en az 2 taranmış belge gereklidir.")
                } else {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Çıktı Adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier.height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(allDocuments, key = { it.document.id }) { doc ->
                            val isSel = doc.document.id in selectedIds
                            Surface(
                                onClick = {
                                    selectedIds = if (isSel) selectedIds - doc.document.id else selectedIds + doc.document.id
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.document.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${doc.pages.size} sayfa",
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
        },
        confirmButton = {
            TextButton(
                enabled = selectedIds.size >= 2,
                onClick = {
                    val chosen = allDocuments.filter { it.document.id in selectedIds }
                    onConfirm(chosen, title)
                }
            ) { Text("Birleştir ve Paylaş") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
internal fun ToolsQrResultDialog(
    isLoading: Boolean,
    resultText: String?,
    error: String?,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("QR / Barkod Okuma") },
        text = {
            when {
                isLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Kod analiz ediliyor…")
                }
                error != null -> Text(error, color = MaterialTheme.colorScheme.error)
                else -> Text(resultText.orEmpty())
            }
        },
        confirmButton = {
            if (resultText != null) {
                TextButton(onClick = { onCopy(resultText) }) { Text("Kopyala") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}
