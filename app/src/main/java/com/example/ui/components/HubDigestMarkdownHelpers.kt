package com.example.ui.components

import com.example.scanner.ArchiveChatMessage
import com.example.scanner.SavedMeetingRecord

fun formatArchiveConversationAsMarkdown(
    messages: List<ArchiveChatMessage>,
    pinnedIds: Set<String> = emptySet(),
    pinnedOnly: Boolean = false
): String {
    val chosen = if (pinnedOnly) messages.filter { it.id in pinnedIds } else messages
    if (chosen.isEmpty()) return ""
    val sb = StringBuilder()
    sb.append(if (pinnedOnly) "# Sabitlenmiş Arşiv Yanıtları\n\n" else "# Arşiv Asistanı Sohbet Özeti\n\n")
    chosen.forEach { msg ->
        val header = if (msg.isUser) "**Soru:**" else "**Yanıt:**"
        val pinBadge = if (msg.id in pinnedIds && !pinnedOnly) " (Sabitli)" else ""
        sb.append(header).append(pinBadge).append(' ').append(msg.text.trim()).append('\n')
        if (msg.citations.isNotEmpty()) {
            sb.append("- Kaynaklar: ").append(msg.citations.joinToString(", ") { it.title }).append('\n')
        }
        sb.append('\n')
    }
    return sb.toString().trim()
}

fun formatOpenMeetingTasksAsMarkdown(records: List<SavedMeetingRecord>): String {
    val openSections = records.mapNotNull { rec ->
        val openItems = rec.result.actionItems.mapIndexedNotNull { idx, item ->
            if (idx !in rec.completedActionIndices) item else null
        }
        if (openItems.isEmpty()) null else rec.title.ifBlank { "Toplantı Tutanağı" } to openItems
    }
    if (openSections.isEmpty()) return ""
    val totalCount = openSections.sumOf { it.second.size }
    val sb = StringBuilder()
    sb.append("# Açık Toplantı Görevleri ($totalCount)\n\n")
    openSections.forEach { (title, items) ->
        sb.append("## ").append(title).append('\n')
        items.forEach { item ->
            val ownerPart = if (item.owner.isNotBlank()) " (@${item.owner.trim()})" else ""
            val duePart = if (item.dueDate.isNotBlank()) " — Son: ${item.dueDate.trim()}" else ""
            sb.append("- [ ] ").append(item.task.trim()).append(ownerPart).append(duePart).append('\n')
        }
        sb.append('\n')
    }
    return sb.toString().trim()
}

fun formatDailyControlBriefingAsMarkdown(
    overdueTitles: List<String>,
    todayTitles: List<String>,
    openMeetingTasks: List<String>,
    openDocTasks: List<String>
): String {
    val sb = StringBuilder()
    sb.append("# Günlük Kontrol Özeti\n\n")
    if (overdueTitles.isNotEmpty()) {
        sb.append("## Geciken Hatırlatıcılar (${overdueTitles.size})\n")
        overdueTitles.forEach { sb.append("- [ ] ").append(it.trim()).append('\n') }
        sb.append('\n')
    }
    if (todayTitles.isNotEmpty()) {
        sb.append("## Bugün (${todayTitles.size})\n")
        todayTitles.forEach { sb.append("- [ ] ").append(it.trim()).append('\n') }
        sb.append('\n')
    }
    if (openMeetingTasks.isNotEmpty()) {
        sb.append("## Açık Toplantı Görevleri (${openMeetingTasks.size})\n")
        openMeetingTasks.forEach { sb.append("- [ ] ").append(it.trim()).append('\n') }
        sb.append('\n')
    }
    if (openDocTasks.isNotEmpty()) {
        sb.append("## Açık Belge Görevleri (${openDocTasks.size})\n")
        openDocTasks.forEach { sb.append("- [ ] ").append(it.trim()).append('\n') }
        sb.append('\n')
    }
    return sb.toString().trim()
}
