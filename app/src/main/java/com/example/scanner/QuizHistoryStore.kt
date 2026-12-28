package com.example.scanner

import android.content.Context
import android.util.Log
import com.example.core.CrashGuard
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class QuizAttemptRecord(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val totalQuestions: Int,
    val correctCount: Int,
    val durationSeconds: Int,
    val difficultyLabel: String = "Orta",
    val missedQuestions: List<String> = emptyList(),
    val questions: List<StudyQuizQuestion> = emptyList(),
    val selectedAnswers: Map<Int, Int> = emptyMap()
) {
    val scorePercent: Int
        get() = if (totalQuestions > 0) ((correctCount * 100f) / totalQuestions).toInt() else 0
}

/**
 * Local persistent JSON store for quiz attempt history and mastery progress.
 */
object QuizHistoryStore {
    private const val TAG = "QuizHistoryStore"
    private const val FILE_NAME = "quiz_history.json"

    private fun storeFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun loadAll(context: Context): List<QuizAttemptRecord> {
        val file = storeFile(context)
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val missedArr = o.optJSONArray("missedQuestions")
                    val missed = buildList {
                        if (missedArr != null) {
                            for (j in 0 until missedArr.length()) {
                                val s = missedArr.optString(j, "").trim()
                                if (s.isNotEmpty()) add(s)
                            }
                        }
                    }
                    val qArr = o.optJSONArray("questions")
                    val questions = buildList {
                        if (qArr != null) {
                            for (j in 0 until qArr.length()) {
                                val qo = qArr.optJSONObject(j) ?: continue
                                val optsArr = qo.optJSONArray("options") ?: continue
                                val opts = buildList {
                                    for (k in 0 until optsArr.length()) {
                                        val opt = optsArr.optString(k, "").trim()
                                        if (opt.isNotEmpty()) add(opt)
                                    }
                                }
                                val qText = qo.optString("question", "").trim()
                                if (qText.isNotEmpty() && opts.size >= 2) {
                                    add(
                                        StudyQuizQuestion(
                                            question = qText,
                                            options = opts,
                                            correctIndex = qo.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                                            explanation = qo.optString("explanation", "").trim()
                                        )
                                    )
                                }
                            }
                        }
                    }
                    val ansObj = o.optJSONObject("selectedAnswers")
                    val answers = buildMap {
                        if (ansObj != null) {
                            ansObj.keys().forEach { key ->
                                key.toIntOrNull()?.let { idx ->
                                    put(idx, ansObj.optInt(key, -1))
                                }
                            }
                        }
                    }
                    add(
                        QuizAttemptRecord(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", "Quiz"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            totalQuestions = o.optInt("totalQuestions", questions.size),
                            correctCount = o.optInt("correctCount", 0),
                            durationSeconds = o.optInt("durationSeconds", 0),
                            difficultyLabel = o.optString("difficultyLabel", "Orta"),
                            missedQuestions = missed,
                            questions = questions,
                            selectedAnswers = answers
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load quiz history", e)
            CrashGuard.recordException(context, "Quiz Geçmişi Okuma", e)
            emptyList()
        }
    }

    fun saveAll(context: Context, records: List<QuizAttemptRecord>) {
        try {
            val arr = JSONArray()
            records.take(60).forEach { rec ->
                arr.put(JSONObject().apply {
                    put("id", rec.id)
                    put("title", rec.title)
                    put("createdAt", rec.createdAt)
                    put("totalQuestions", rec.totalQuestions)
                    put("correctCount", rec.correctCount)
                    put("durationSeconds", rec.durationSeconds)
                    put("difficultyLabel", rec.difficultyLabel)
                    put("missedQuestions", JSONArray(rec.missedQuestions))
                    put("questions", JSONArray().apply {
                        rec.questions.forEach { q ->
                            put(JSONObject().apply {
                                put("question", q.question)
                                put("options", JSONArray(q.options))
                                put("correctIndex", q.correctIndex)
                                put("explanation", q.explanation)
                            })
                        }
                    })
                    put("selectedAnswers", JSONObject().apply {
                        rec.selectedAnswers.forEach { (k, v) -> put(k.toString(), v) }
                    })
                })
            }
            storeFile(context).writeText(arr.toString(), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save quiz history", e)
            CrashGuard.recordException(context, "Quiz Geçmişi Kaydetme", e)
        }
    }
}
