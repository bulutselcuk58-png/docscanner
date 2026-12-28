package com.example.scanner

import android.content.Context
import android.util.Log
import com.example.core.CrashGuard
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Simple persistent JSON store for saved voice meeting recordings and AI minutes.
 */
object MeetingRecordsStore {

    private const val TAG = "MeetingRecordsStore"
    private const val FILE_NAME = "meeting_records.json"

    private fun storeFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun loadAll(context: Context): List<SavedMeetingRecord> {
        val file = storeFile(context)
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val resObj = o.optJSONObject("result") ?: continue
                    val attendees = readStringList(resObj.optJSONArray("attendees"))
                    val decisions = readStringList(resObj.optJSONArray("decisions"))
                    val actionsArr = resObj.optJSONArray("actionItems")
                    val actions = buildList {
                        if (actionsArr != null) {
                            for (j in 0 until actionsArr.length()) {
                                val a = actionsArr.optJSONObject(j) ?: continue
                                val task = a.optString("task", "").trim()
                                if (task.isNotEmpty()) {
                                    add(
                                        MeetingActionItem(
                                            task = task,
                                            owner = a.optString("owner", "").trim(),
                                            dueDate = a.optString("dueDate", "").trim()
                                        )
                                    )
                                }
                            }
                        }
                    }
                    val speakersArr = resObj.optJSONArray("speakerTranscript")
                    val speakers = buildList {
                        if (speakersArr != null) {
                            for (j in 0 until speakersArr.length()) {
                                val s = speakersArr.optJSONObject(j) ?: continue
                                val statement = s.optString("statement", "").trim()
                                if (statement.isNotEmpty()) {
                                    add(
                                        MeetingSpeakerSegment(
                                            speaker = s.optString("speaker", "Konuşmacı").trim().ifBlank { "Konuşmacı" },
                                            timestamp = s.optString("timestamp", "").trim(),
                                            statement = statement
                                        )
                                    )
                                }
                            }
                        }
                    }
                    val doneArr = o.optJSONArray("completedActionIndices")
                    val doneSet = buildSet {
                        if (doneArr != null) {
                            for (j in 0 until doneArr.length()) {
                                val idx = doneArr.optInt(j, -1)
                                if (idx >= 0) add(idx)
                            }
                        }
                    }
                    add(
                        SavedMeetingRecord(
                            id = o.optString("id", java.util.UUID.randomUUID().toString()),
                            title = o.optString("title", "Toplantı Kaydı"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            audioFilePath = o.optString("audioFilePath", "").ifBlank { null },
                            audioDisplayName = o.optString("audioDisplayName", ""),
                            result = AiMeetingMinutesResult(
                                title = resObj.optString("title", o.optString("title", "Toplantı Özeti")),
                                summary = resObj.optString("summary", ""),
                                attendees = attendees,
                                decisions = decisions,
                                actionItems = actions,
                                nextMeetingDate = resObj.optString("nextMeetingDate", ""),
                                speakerTranscript = speakers,
                                durationHint = resObj.optString("durationHint", "")
                            ),
                            completedActionIndices = doneSet,
                            linkedDocumentId = o.optLong("linkedDocumentId", -1L).takeIf { it > 0L }
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load meeting records", e)
            CrashGuard.recordException(context, "Toplantı Kayıtları Okuma", e)
            emptyList()
        }
    }

    fun saveAll(context: Context, records: List<SavedMeetingRecord>) {
        try {
            val arr = JSONArray()
            records.take(100).forEach { rec ->
                val res = rec.result
                val resObj = JSONObject().apply {
                    put("title", res.title)
                    put("summary", res.summary)
                    put("nextMeetingDate", res.nextMeetingDate)
                    put("durationHint", res.durationHint)
                    put("attendees", JSONArray(res.attendees))
                    put("decisions", JSONArray(res.decisions))
                    put("actionItems", JSONArray().apply {
                        res.actionItems.forEach { a ->
                            put(JSONObject().apply {
                                put("task", a.task)
                                put("owner", a.owner)
                                put("dueDate", a.dueDate)
                            })
                        }
                    })
                    put("speakerTranscript", JSONArray().apply {
                        res.speakerTranscript.forEach { s ->
                            put(JSONObject().apply {
                                put("speaker", s.speaker)
                                put("timestamp", s.timestamp)
                                put("statement", s.statement)
                            })
                        }
                    })
                }
                arr.put(JSONObject().apply {
                    put("id", rec.id)
                    put("title", rec.title)
                    put("createdAt", rec.createdAt)
                    put("audioFilePath", rec.audioFilePath ?: "")
                    put("audioDisplayName", rec.audioDisplayName)
                    put("completedActionIndices", JSONArray(rec.completedActionIndices.sorted()))
                    rec.linkedDocumentId?.let { put("linkedDocumentId", it) }
                    put("result", resObj)
                })
            }
            storeFile(context).writeText(arr.toString(), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save meeting records", e)
            CrashGuard.recordException(context, "Toplantı Kayıtları Kaydetme", e)
        }
    }

    private fun readStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }
}
