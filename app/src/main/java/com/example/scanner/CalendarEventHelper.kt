package com.example.scanner

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.FileProvider
import com.example.core.CrashGuard
import com.example.core.safeStartActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

object CalendarEventHelper {

    private const val TAG = "CalendarEventHelper"

    fun parseIsoDateToMillis(dateIso: String, timeText: String = ""): Long? {
        val cleanDate = dateIso.trim()
        if (cleanDate.isEmpty()) return null
        val parsed = runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
            }
            fmt.parse(cleanDate)
        }.getOrNull() ?: return null

        val cal = Calendar.getInstance().apply {
            time = parsed
            val timeMatch = Regex("^(\\d{1,2}):(\\d{2})$").find(timeText.trim())
            if (timeMatch != null) {
                set(Calendar.HOUR_OF_DAY, timeMatch.groupValues[1].toInt().coerceIn(0, 23))
                set(Calendar.MINUTE, timeMatch.groupValues[2].toInt().coerceIn(0, 59))
            } else {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
            }
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatDisplayDate(dateIso: String): String {
        val millis = parseIsoDateToMillis(dateIso) ?: return dateIso
        val fmt = SimpleDateFormat("d MMMM yyyy, EEEE", Locale.forLanguageTag("tr-TR"))
        return fmt.format(millis)
    }

    fun openAndroidCalendarInsert(context: Context, event: AiExtractedDeadline): Boolean {
        val startMs = parseIsoDateToMillis(event.dateIso, event.timeText) ?: return false
        val hasExplicitTime = Regex("^\\d{1,2}:\\d{2}$").matches(event.timeText.trim())
        val endMs = if (hasExplicitTime) startMs + 60 * 60 * 1000L else startMs + 24 * 60 * 60 * 1000L
        return try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, event.title)
                putExtra(
                    CalendarContract.Events.DESCRIPTION,
                    buildString {
                        append(event.eventType.label)
                        if (event.notes.isNotBlank()) {
                            append(" — ")
                            append(event.notes)
                        }
                    }
                )
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
                putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, !hasExplicitTime)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            safeStartActivity(
                context = context,
                intent = intent,
                source = "Takvim Etkinliği Açma",
                fallbackMessage = "Cihazda takvim uygulaması bulunamadı."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unable to open calendar insert intent", e)
            CrashGuard.recordException(context, "Takvim Etkinliği Açma", e)
            false
        }
    }

    private fun escapeIcs(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")

    fun buildIcsContent(events: List<AiExtractedDeadline>): String {
        val stampFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dateCompactFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val dtStamp = stampFmt.format(System.currentTimeMillis())

        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//docscanner//BelgeTakvim//TR")
            appendLine("CALSCALE:GREGORIAN")
            appendLine("METHOD:PUBLISH")

            events.forEach { ev ->
                val startMs = parseIsoDateToMillis(ev.dateIso, ev.timeText) ?: return@forEach
                val hasTime = Regex("^\\d{1,2}:\\d{2}$").matches(ev.timeText.trim())
                appendLine("BEGIN:VEVENT")
                appendLine("UID:${UUID.randomUUID()}@docscanner")
                appendLine("DTSTAMP:$dtStamp")
                if (hasTime) {
                    appendLine("DTSTART:${stampFmt.format(startMs)}")
                    appendLine("DTEND:${stampFmt.format(startMs + 3_600_000L)}")
                } else {
                    appendLine("DTSTART;VALUE=DATE:${dateCompactFmt.format(startMs)}")
                    appendLine("DTEND;VALUE=DATE:${dateCompactFmt.format(startMs + 86_400_000L)}")
                }
                appendLine("SUMMARY:${escapeIcs(ev.title)}")
                val desc = buildString {
                    append(ev.eventType.label)
                    if (ev.notes.isNotBlank()) {
                        append(" - ")
                        append(ev.notes)
                    }
                }
                appendLine("DESCRIPTION:${escapeIcs(desc)}")
                if (ev.suggestedReminderDaysBefore > 0) {
                    appendLine("BEGIN:VALARM")
                    appendLine("TRIGGER:-P${ev.suggestedReminderDaysBefore}D")
                    appendLine("ACTION:DISPLAY")
                    appendLine("DESCRIPTION:${escapeIcs(ev.title)}")
                    appendLine("END:VALARM")
                }
                appendLine("END:VEVENT")
            }

            appendLine("END:VCALENDAR")
        }
    }

    fun shareIcsFile(context: Context, events: List<AiExtractedDeadline>, baseName: String = "belge_tarihler"): Boolean {
        val content = buildIcsContent(events)
        if (!content.contains("BEGIN:VEVENT")) return false
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = baseName
                .replace(Regex("[/\\\\:*?\"<>|]"), "_")
                .trim()
                .ifBlank { "belge_tarihler" }
                .take(50)
            val file = File(dir, "${safeName}_${UUID.randomUUID().toString().take(6)}.ics")
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/calendar"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, baseName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            safeStartActivity(
                context = context,
                intent = Intent.createChooser(intent, "Takvim Dosyası (.ics) Paylaş").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
                source = "Takvim ICS Paylaşımı",
                fallbackMessage = "Takvim dosyasını paylaşabilecek uygulama bulunamadı."
            )
        } catch (e: Exception) {
            Log.e(TAG, "shareIcsFile failed", e)
            CrashGuard.recordException(context, "Takvim ICS Paylaşımı", e)
            false
        }
    }

    fun formatShortTurkishDate(dateIso: String): String {
        val millis = parseIsoDateToMillis(dateIso) ?: return dateIso
        return SimpleDateFormat("d MMM", Locale.forLanguageTag("tr-TR")).format(millis)
    }

    /**
     * Parses common Turkish & ISO date expressions (e.g., "2027-01-15", "25.12.2026",
     * "15 Ocak 2027", "24 Aralık", "yarın", "bugün", "gelecek hafta", "pazartesi").
     */
    fun parseFlexibleTurkishDateIso(
        rawText: String,
        baseMillis: Long = System.currentTimeMillis()
    ): String? {
        val tr = Locale.forLanguageTag("tr-TR")
        val clean = rawText.trim()
        if (clean.isEmpty()) return null
        val lower = clean.lowercase(tr)
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        // 1. ISO date yyyy-MM-dd
        Regex("(\\d{4})-(\\d{1,2})-(\\d{1,2})").find(clean)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val d = m.groupValues[3].toIntOrNull() ?: return@let
            if (mo in 1..12 && d in 1..31) {
                return String.format(Locale.US, "%04d-%02d-%02d", y, mo, d)
            }
        }

        // 2. Numeric dd.MM.yyyy / dd/MM/yyyy / dd-MM-yyyy
        Regex("(\\d{1,2})[./-](\\d{1,2})[./-](\\d{2,4})").find(clean)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val yRaw = m.groupValues[3].toIntOrNull() ?: return@let
            val y = if (yRaw < 100) 2000 + yRaw else yRaw
            if (mo in 1..12 && d in 1..31) {
                return String.format(Locale.US, "%04d-%02d-%02d", y, mo, d)
            }
        }

        // 3. Turkish month names (e.g. "15 Ocak 2027" or "24 Aralık")
        val months = mapOf(
            "ocak" to 1, "oca" to 1,
            "şubat" to 2, "subat" to 2, "şub" to 2, "sub" to 2,
            "mart" to 3, "mar" to 3,
            "nisan" to 4, "nis" to 4,
            "mayıs" to 5, "mayis" to 5, "may" to 5,
            "haziran" to 6, "haz" to 6,
            "temmuz" to 7, "tem" to 7,
            "ağustos" to 8, "agustos" to 8, "ağu" to 8, "agu" to 8,
            "eylül" to 9, "eylul" to 9, "eyl" to 9,
            "ekim" to 10, "eki" to 10,
            "kasım" to 11, "kasim" to 11, "kas" to 11,
            "aralık" to 12, "aralik" to 12, "ara" to 12
        )
        val monthRegex = Regex("(\\d{1,2})\\s+([a-zçğıöşü]+)(?:\\s+(\\d{4}))?")
        monthRegex.find(lower)?.let { m ->
            val d = m.groupValues[1].toIntOrNull()
            val mo = months[m.groupValues[2]]
            if (d != null && d in 1..31 && mo != null) {
                val nowCal = Calendar.getInstance().apply { timeInMillis = baseMillis }
                val explicitYear = m.groupValues[3].toIntOrNull()
                val year = explicitYear ?: run {
                    val candidate = Calendar.getInstance().apply {
                        set(nowCal.get(Calendar.YEAR), mo - 1, d, 9, 0, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    if (candidate.timeInMillis < baseMillis - 24 * 60 * 60 * 1000L) {
                        nowCal.get(Calendar.YEAR) + 1
                    } else {
                        nowCal.get(Calendar.YEAR)
                    }
                }
                return String.format(Locale.US, "%04d-%02d-%02d", year, mo, d)
            }
        }

        // 4. Relative Turkish expressions
        val cal = Calendar.getInstance().apply { timeInMillis = baseMillis }
        when {
            lower.contains("bugün") || lower.contains("bugun") -> return isoFmt.format(cal.time)
            lower.contains("yarın") || lower.contains("yarin") -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                return isoFmt.format(cal.time)
            }
            lower.contains("öbür gün") || lower.contains("ertesi gün") -> {
                cal.add(Calendar.DAY_OF_YEAR, 2)
                return isoFmt.format(cal.time)
            }
            lower.contains("haftaya") || lower.contains("gelecek hafta") || lower.contains("bir hafta") -> {
                cal.add(Calendar.DAY_OF_YEAR, 7)
                return isoFmt.format(cal.time)
            }
            lower.contains("iki hafta") || lower.contains("2 hafta") -> {
                cal.add(Calendar.DAY_OF_YEAR, 14)
                return isoFmt.format(cal.time)
            }
            lower.contains("gelecek ay") || lower.contains("bir ay") -> {
                cal.add(Calendar.MONTH, 1)
                return isoFmt.format(cal.time)
            }
        }

        // 5. Turkish weekday names ("pazartesi", "salı", ...)
        val weekdays = listOf(
            "pazar" to Calendar.SUNDAY,
            "pazartesi" to Calendar.MONDAY,
            "salı" to Calendar.TUESDAY,
            "sali" to Calendar.TUESDAY,
            "çarşamba" to Calendar.WEDNESDAY,
            "carsamba" to Calendar.WEDNESDAY,
            "perşembe" to Calendar.THURSDAY,
            "persembe" to Calendar.THURSDAY,
            "cuma" to Calendar.FRIDAY,
            "cumartesi" to Calendar.SATURDAY
        ).sortedByDescending { it.first.length } // check "pazartesi" before "pazar"

        weekdays.firstOrNull { lower.contains(it.first) }?.let { (_, targetDay) ->
            var diff = targetDay - cal.get(Calendar.DAY_OF_WEEK)
            if (diff <= 0) diff += 7
            cal.add(Calendar.DAY_OF_YEAR, diff)
            return isoFmt.format(cal.time)
        }

        return null
    }

    /**
     * Converts meeting minutes (next meeting date, action items, dated decisions)
     * into structured calendar events ready for Android Calendar insert or `.ics` export.
     */
    fun buildMeetingCalendarEvents(
        result: AiMeetingMinutesResult,
        baseMillis: Long = System.currentTimeMillis()
    ): List<AiExtractedDeadline> {
        val events = mutableListOf<AiExtractedDeadline>()
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        if (result.nextMeetingDate.isNotBlank()) {
            val nextIso = parseFlexibleTurkishDateIso(result.nextMeetingDate, baseMillis)
            if (nextIso != null) {
                val timeMatch = Regex("(\\d{1,2}:\\d{2})").find(result.nextMeetingDate)?.groupValues?.get(1).orEmpty()
                events.add(
                    AiExtractedDeadline(
                        title = "Sonraki Toplantı: ${result.title.ifBlank { "Ekip Toplantısı" }}",
                        dateIso = nextIso,
                        timeText = timeMatch,
                        eventType = DeadlineEventType.APPOINTMENT,
                        notes = result.summary.take(180),
                        suggestedReminderDaysBefore = 1
                    )
                )
            }
        }

        val defaultTaskDate = Calendar.getInstance().apply {
            timeInMillis = baseMillis
            add(Calendar.DAY_OF_YEAR, 1)
            if (get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY) add(Calendar.DAY_OF_YEAR, 2)
            if (get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) add(Calendar.DAY_OF_YEAR, 1)
        }.let { isoFmt.format(it.time) }

        result.actionItems.forEach { item ->
            val parsedIso = parseFlexibleTurkishDateIso(item.dueDate, baseMillis)
            val dateIso = parsedIso ?: defaultTaskDate
            val timeMatch = Regex("(\\d{1,2}:\\d{2})").find(item.dueDate)?.groupValues?.get(1).orEmpty()
            val notes = buildList {
                if (item.owner.isNotBlank()) add("Sorumlu: ${item.owner}")
                if (item.dueDate.isNotBlank() && parsedIso == null) add("Not tarihi: ${item.dueDate}")
                if (result.title.isNotBlank()) add("Toplantı: ${result.title}")
            }.joinToString(" • ")
            events.add(
                AiExtractedDeadline(
                    title = item.task.take(90),
                    dateIso = dateIso,
                    timeText = timeMatch,
                    eventType = DeadlineEventType.OTHER,
                    notes = notes,
                    suggestedReminderDaysBefore = 1
                )
            )
        }

        result.decisions.forEachIndexed { idx, decision ->
            val parsedIso = parseFlexibleTurkishDateIso(decision, baseMillis) ?: return@forEachIndexed
            events.add(
                AiExtractedDeadline(
                    title = "Karar ${idx + 1}: ${decision.take(70)}",
                    dateIso = parsedIso,
                    timeText = "",
                    eventType = DeadlineEventType.OTHER,
                    notes = decision,
                    suggestedReminderDaysBefore = 0
                )
            )
        }

        return events
    }
}
