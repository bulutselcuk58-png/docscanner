package com.example.ui.components

import com.example.data.DocumentWithPages
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formats overdue and upcoming reminders into a concise Turkish checklist digest
 * suitable for clipboard copy or quick sharing.
 */
fun formatRemindersDigestForCopy(
    overdueDocs: List<DocumentWithPages>,
    upcomingDocs: List<DocumentWithPages>
): String {
    if (overdueDocs.isEmpty() && upcomingDocs.isEmpty()) return ""
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("tr-TR"))
    return buildString {
        appendLine("Hatırlatıcı Özeti (${overdueDocs.size + upcomingDocs.size})")
        if (overdueDocs.isNotEmpty()) {
            appendLine()
            appendLine("Süresi Geçenler (${overdueDocs.size}):")
            overdueDocs.forEach { dwp ->
                val dateLabel = dwp.document.reminderAt?.let { fmt.format(Date(it)) } ?: "Tarihsiz"
                val note = dwp.document.reminderNote.trim()
                val line = if (note.isNotEmpty()) {
                    "• ${dwp.document.title} — $dateLabel ($note)"
                } else {
                    "• ${dwp.document.title} — $dateLabel"
                }
                appendLine(line)
            }
        }
        if (upcomingDocs.isNotEmpty()) {
            appendLine()
            appendLine("Yaklaşanlar (${upcomingDocs.size}):")
            upcomingDocs.forEach { dwp ->
                val dateLabel = dwp.document.reminderAt?.let { fmt.format(Date(it)) } ?: "Tarihsiz"
                val note = dwp.document.reminderNote.trim()
                val line = if (note.isNotEmpty()) {
                    "• ${dwp.document.title} — $dateLabel ($note)"
                } else {
                    "• ${dwp.document.title} — $dateLabel"
                }
                appendLine(line)
            }
        }
    }.trim()
}
