package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CrashReport
import com.example.ui.components.SettingsSectionCard

@Composable
internal fun SettingsDiagnosticsSection(
    crashHistory: List<CrashReport>,
    lastCrashReport: CrashReport?,
    onOpenHealthCheck: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenResetPreferences: () -> Unit
) {
    SettingsSectionCard(
        title = "Teşhis & Sistem",
        icon = Icons.Rounded.HealthAndSafety
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenHealthCheck() }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("settings_health_check_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Sistem Sağlık Kontrolü", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Veritabanı, depolama, izinler ve güvenlik durumunu test et",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenDiagnostics() }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("settings_crash_diagnostics_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.BugReport,
                contentDescription = null,
                tint = if (crashHistory.isNotEmpty() || lastCrashReport != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Hata Günlüğü & Teşhis", style = MaterialTheme.typography.titleSmall)
                val count = crashHistory.size
                Text(
                    text = when {
                        count > 0 -> "$count kayıt • Son: ${crashHistory.first().exceptionClass} (${crashHistory.first().source})"
                        lastCrashReport != null -> "Son hata: ${lastCrashReport.exceptionClass} (${lastCrashReport.source})"
                        else -> "Kayıtlı beklenmeyen hata yok"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (count > 0 || lastCrashReport != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenResetPreferences() }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("settings_reset_preferences_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tercihleri Varsayılana Sıfırla",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "Tema, tarama ve PDF tercihlerini sıfırlar; belgeler, PIN ve bulut hesabı korunur",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
