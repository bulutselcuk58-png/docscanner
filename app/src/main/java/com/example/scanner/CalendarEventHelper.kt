package com.example.scanner

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.FileProvider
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
        val fmt = SimpleDateFormat("d MMMM yyyy, EEEE", Locale("tr", "TR"))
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
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Unable to open calendar insert intent", e)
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
            context.startActivity(
                Intent.createChooser(intent, "Takvim Dosyası (.ics) Paylaş").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "shareIcsFile failed", e)
            false
        }
    }
}
