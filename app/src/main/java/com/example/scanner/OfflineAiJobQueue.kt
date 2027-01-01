package com.example.scanner

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class OfflineAiJobType(val label: String) {
    SUMMARY("YZ Belge Özeti"),
    CLASSIFICATION("Akıllı Sınıflandırma"),
    KEY_ENTITIES("Önemli Bilgi Çıkarımı")
}

enum class OfflineAiJobStatus {
    PENDING,
    COMPLETED,
    FAILED
}

data class OfflineAiJob(
    val id: String = UUID.randomUUID().toString(),
    val documentId: Long,
    val documentTitle: String,
    val jobType: OfflineAiJobType,
    val createdAtMs: Long = System.currentTimeMillis(),
    val status: OfflineAiJobStatus = OfflineAiJobStatus.PENDING
)

/**
 * Persists deferred cloud AI tasks in app storage so offline requests automatically run when connectivity returns.
 */
object OfflineAiJobQueue {
    private const val FILE_NAME = "offline_ai_queue.json"
    private val lock = Any()

    fun loadAll(context: Context): List<OfflineAiJob> = synchronized(lock) {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return runCatching {
            deserialize(file.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    fun enqueue(
        context: Context,
        documentId: Long,
        documentTitle: String,
        jobType: OfflineAiJobType
    ): OfflineAiJob = synchronized(lock) {
        val existing = loadAll(context).toMutableList()
        val duplicate = existing.firstOrNull {
            it.documentId == documentId &&
                it.jobType == jobType &&
                it.status == OfflineAiJobStatus.PENDING
        }
        if (duplicate != null) return duplicate
        val job = OfflineAiJob(
            documentId = documentId,
            documentTitle = documentTitle,
            jobType = jobType
        )
        existing.add(job)
        saveAllInternal(context, existing)
        job
    }

    fun updateStatus(
        context: Context,
        jobId: String,
        status: OfflineAiJobStatus
    ) = synchronized(lock) {
        val updated = loadAll(context).map { job ->
            if (job.id == jobId) job.copy(status = status) else job
        }
        saveAllInternal(context, updated)
    }

    fun clearCompletedAndFailed(context: Context) = synchronized(lock) {
        val remaining = loadAll(context).filter { it.status == OfflineAiJobStatus.PENDING }
        saveAllInternal(context, remaining)
    }

    fun clearAll(context: Context) = synchronized(lock) {
        saveAllInternal(context, emptyList())
    }

    fun pendingCount(context: Context): Int = loadAll(context).count { it.status == OfflineAiJobStatus.PENDING }

    fun serialize(jobs: List<OfflineAiJob>): String {
        val array = JSONArray()
        jobs.forEach { job ->
            array.put(
                JSONObject()
                    .put("id", job.id)
                    .put("documentId", job.documentId)
                    .put("documentTitle", job.documentTitle)
                    .put("jobType", job.jobType.name)
                    .put("createdAtMs", job.createdAtMs)
                    .put("status", job.status.name)
            )
        }
        return array.toString()
    }

    fun deserialize(rawJson: String): List<OfflineAiJob> {
        if (rawJson.isBlank()) return emptyList()
        val array = JSONArray(rawJson)
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val type = runCatching {
                    OfflineAiJobType.valueOf(obj.optString("jobType", OfflineAiJobType.SUMMARY.name))
                }.getOrDefault(OfflineAiJobType.SUMMARY)
                val status = runCatching {
                    OfflineAiJobStatus.valueOf(obj.optString("status", OfflineAiJobStatus.PENDING.name))
                }.getOrDefault(OfflineAiJobStatus.PENDING)
                add(
                    OfflineAiJob(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        documentId = obj.optLong("documentId", -1L),
                        documentTitle = obj.optString("documentTitle", ""),
                        jobType = type,
                        createdAtMs = obj.optLong("createdAtMs", 0L),
                        status = status
                    )
                )
            }
        }.filter { it.documentId > 0L }
    }

    private fun saveAllInternal(context: Context, jobs: List<OfflineAiJob>) {
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            file.writeText(serialize(jobs), Charsets.UTF_8)
        }
    }
}
