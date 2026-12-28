package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.CrashReport
import com.example.core.HealthCheckItem
import com.example.core.HealthCheckStatus
import com.example.core.formattedHistoryReport
import com.example.core.summarizeHealthChecks
import com.example.data.SettingsBackupPayload
import com.example.data.formatSettingsBackupPreviewSummary

fun resolveRecommendedToolIdsForProfile(profile: String): List<String> = when (profile.uppercase()) {
    "STUDENT" -> listOf(
        "study",
        "handwriting",
        "plain",
        "bilingual_translate",
        "audio",
        "pdf_nup_layout"
    )
    "PERSONAL" -> listOf(
        "form_extractor",
        "warranty",
        "inventory",
        "vault",
        "deadline",
        "smart_redact"
    )
    else -> listOf(
        "anomaly_audit",
        "contract",
        "table",
        "pdf_form_fill",
        "pdf_target_packager",
        "receipts"
    )
}

enum class SettingsCategoryFilter(val key: String, val label: String) {
    ALL("ALL", "Tümü"),
    SCAN_APPEARANCE("SCAN_APPEARANCE", "Tarama & Görünüm"),
    NAMING_PDF("NAMING_PDF", "İsim & PDF"),
    SECURITY("SECURITY", "Güvenlik"),
    BACKUP_ARCHIVE("BACKUP_ARCHIVE", "Yedek & Arşiv"),
    SYSTEM("SYSTEM", "Teşhis & Sistem")
}

fun matchesSettingsQuery(query: String, vararg keywords: String): Boolean {
    val q = normalizeTurkishSearch(query.trim())
    if (q.isEmpty()) return true
    return keywords.any { normalizeTurkishSearch(it).contains(q) }
}

fun shouldShowSettingsSection(
    selectedCategory: SettingsCategoryFilter,
    sectionCategory: SettingsCategoryFilter,
    query: String,
    vararg keywords: String
): Boolean {
    val categoryMatches = selectedCategory == SettingsCategoryFilter.ALL || selectedCategory == sectionCategory
    if (!categoryMatches) return false
    return matchesSettingsQuery(query, *keywords)
}

data class ProfileSpotlightItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
fun ToolsProfileSpotlightSection(
    usageProfile: String,
    items: List<ProfileSpotlightItem>,
    onChangeUsageProfile: (String) -> Unit,
    onSelectItem: (ProfileSpotlightItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val profileLabel = when (usageProfile.uppercase()) {
        "STUDENT" -> "Öğrenci"
        "PERSONAL" -> "Kişisel"
        else -> "İş"
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tools_profile_spotlight_section")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Sizin İçin Önerilenler",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$profileLabel Profili",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "BUSINESS" to "İş",
                    "STUDENT" to "Öğrenci",
                    "PERSONAL" to "Kişisel"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = usageProfile.equals(key, ignoreCase = true),
                        onClick = { onChangeUsageProfile(key) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("tools_profile_${key.lowercase()}")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { entry ->
                            Surface(
                                onClick = { onSelectItem(entry) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, entry.color.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("tools_spotlight_card_${entry.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(entry.color.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = null,
                                            tint = entry.color,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun <T> SettingsOptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    optionDescriptions: Map<T, String> = emptyMap()
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                options.forEach { (value, label) ->
                    val desc = optionDescriptions[value]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            if (!desc.isNullOrBlank()) {
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun SettingsHealthCheckDialog(
    loading: Boolean,
    results: List<HealthCheckItem>,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sistem Sağlık Kontrolü") },
        text = {
            if (loading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Bileşenler kontrol ediliyor…", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = summarizeHealthChecks(results),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    results.forEach { item ->
                        val statusColor = when (item.status) {
                            HealthCheckStatus.OK -> MaterialTheme.colorScheme.primary
                            HealthCheckStatus.WARNING -> MaterialTheme.colorScheme.tertiary
                            HealthCheckStatus.ERROR -> MaterialTheme.colorScheme.error
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = when (item.status) {
                                        HealthCheckStatus.OK -> Icons.Rounded.CheckCircle
                                        HealthCheckStatus.WARNING -> Icons.Rounded.WarningAmber
                                        HealthCheckStatus.ERROR -> Icons.Rounded.ErrorOutline
                                    },
                                    contentDescription = item.status.label,
                                    tint = statusColor
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = item.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = item.status.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onRefresh,
                enabled = !loading,
                modifier = Modifier.testTag("settings_health_check_refresh_btn")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Yeniden Kontrol Et")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@Composable
fun SettingsDiagnosticsDialog(
    reportsToDisplay: List<CrashReport>,
    onShare: (String) -> Unit,
    onCopy: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val combinedText = remember(reportsToDisplay) { formattedHistoryReport(reportsToDisplay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (reportsToDisplay.isEmpty()) "Hata Günlüğü & Teşhis"
                else "Hata Günlüğü (${reportsToDisplay.size}/10)"
            )
        },
        text = {
            if (reportsToDisplay.isEmpty()) {
                Text(
                    text = "Cihazda kayıtlı herhangi bir çökme veya beklenmeyen hata günlüğü bulunmuyor.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Son 10 beklenmeyen hata burada saklanır. Kopyalayıp veya paylaşarak inceleyebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    reportsToDisplay.forEachIndexed { idx, entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1} • ${entry.source} • ${entry.exceptionClass}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = entry.formattedSummary(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (reportsToDisplay.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { onShare(combinedText) },
                        modifier = Modifier.testTag("settings_diagnostics_share_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paylaş")
                    }
                    TextButton(
                        onClick = { onCopy(combinedText) },
                        modifier = Modifier.testTag("settings_diagnostics_copy_btn")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kopyala")
                    }
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Tamam") }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (reportsToDisplay.isNotEmpty()) {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("settings_diagnostics_clear_btn")
                    ) {
                        Text("Temizle", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Kapat") }
            }
        }
    )
}

@Composable
fun SettingsBackupPreviewDialog(
    pendingBackupPreview: SettingsBackupPayload,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val summaryLines = remember(pendingBackupPreview) {
        formatSettingsBackupPreviewSummary(pendingBackupPreview)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ayar Yedeğini Geri Yükle") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Aşağıdaki tercihler mevcut ayarların üzerine yazılacaktır. PIN kilidi ve bulut hesap bilgileri değiştirilmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                summaryLines.forEach { line ->
                    Text(
                        text = "• $line",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("settings_confirm_import_backup_btn")
            ) {
                Text("Geri Yükle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
fun SettingsResetConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tercihleri Sıfırla") },
        text = {
            Text(
                text = "Tema, tarama, PDF, isimlendirme ve otomatik taşıma tercihleri varsayılan değerlerine döner. Kayıtlı belgeleriniz, klasörleriniz, PIN kilidiniz ve Google/bulut hesabınız etkilenmez.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("settings_reset_preferences_confirm_btn")
            ) {
                Text("Sıfırla", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}
