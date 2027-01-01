package com.example.scanner

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.NetworkConnectivityMonitor
import com.example.data.AppDatabase
import com.example.data.DocumentRepository
import com.example.security.VaultSecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * WorkManager worker that automatically drains queued offline AI jobs once internet connectivity returns.
 */
class OfflineAiQueueWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!NetworkConnectivityMonitor.isCurrentlyOnline(applicationContext)) {
            return@withContext Result.retry()
        }

        val pendingJobs = OfflineAiJobQueue.loadAll(applicationContext)
            .filter { it.status == OfflineAiJobStatus.PENDING }
        if (pendingJobs.isEmpty()) {
            return@withContext Result.success()
        }

        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.scanDao()
        val repository = DocumentRepository(dao)
        val analyzer = AiDocumentAnalyzer()
        val classifier = AiDocumentClassifier()
        val folders = runCatching { repository.getAllFoldersOnce() }.getOrDefault(emptyList())

        var shouldRetry = false

        for (job in pendingJobs) {
            val docWithPages = dao.getDocumentByIdOnce(job.documentId)
            if (docWithPages == null) {
                OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.FAILED)
                continue
            }

            try {
                when (job.jobType) {
                    OfflineAiJobType.CLASSIFICATION -> {
                        val coverPath = docWithPages.coverPath
                        val bitmap = coverPath?.let { path ->
                            val readable = VaultSecurityManager.resolveReadablePath(applicationContext, path)
                            DocumentImageProcessor.loadBitmapFromFile(readable, 1024)
                        }
                        try {
                            when (
                                val outcome = classifier.classifyDocument(
                                    sourceBitmap = bitmap,
                                    ocrText = docWithPages.document.extractedText,
                                    currentTitle = docWithPages.document.title,
                                    existingFolders = folders
                                )
                            ) {
                                is AiClassificationOutcome.Success -> {
                                    val c = outcome.classification
                                    dao.updateCategory(job.documentId, c.category.key)
                                    val mergedTags = mergeClassificationTags(
                                        kind = c.kind,
                                        category = c.category,
                                        detectedEntity = c.detectedEntity,
                                        aiTags = c.tags,
                                        existingTags = docWithPages.document.tagList,
                                        maxTags = 6
                                    )
                                    if (mergedTags.isNotEmpty()) {
                                        dao.updateTags(job.documentId, mergedTags.joinToString(","))
                                    }
                                    OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.COMPLETED)
                                }
                                is AiClassificationOutcome.Error -> {
                                    if (NetworkConnectivityMonitor.isOfflineFailure(RuntimeException(outcome.message))) {
                                        shouldRetry = true
                                    } else {
                                        OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.FAILED)
                                    }
                                }
                            }
                        } finally {
                            if (bitmap != null && !bitmap.isRecycled) bitmap.recycle()
                        }
                    }

                    OfflineAiJobType.SUMMARY -> {
                        val coverPath = docWithPages.coverPath ?: run {
                            OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.FAILED)
                            continue
                        }
                        val readable = VaultSecurityManager.resolveReadablePath(applicationContext, coverPath)
                        val bitmap = DocumentImageProcessor.loadBitmapFromFile(readable, 1280)
                        if (bitmap == null) {
                            OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.FAILED)
                            continue
                        }
                        try {
                            when (val outcome = analyzer.summarizeDocument(bitmap)) {
                                is AiSummaryOutcome.Success -> {
                                    val updatedText = docWithPages.document.extractedText
                                    if (updatedText.isBlank() && outcome.summary.summary.isNotBlank()) {
                                        dao.updateExtractedText(job.documentId, outcome.summary.summary)
                                    }
                                    OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.COMPLETED)
                                }
                                is AiSummaryOutcome.Error -> {
                                    if (NetworkConnectivityMonitor.isOfflineFailure(RuntimeException(outcome.message))) {
                                        shouldRetry = true
                                    } else {
                                        OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.FAILED)
                                    }
                                }
                            }
                        } finally {
                            if (!bitmap.isRecycled) bitmap.recycle()
                        }
                    }

                    OfflineAiJobType.KEY_ENTITIES -> {
                        val text = docWithPages.document.extractedText
                        if (text.isBlank()) {
                            OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.FAILED)
                        } else {
                            OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.COMPLETED)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Deferred AI job failed for doc ${job.documentId}", e)
                if (NetworkConnectivityMonitor.isOfflineFailure(e)) {
                    shouldRetry = true
                } else {
                    OfflineAiJobQueue.updateStatus(applicationContext, job.id, OfflineAiJobStatus.FAILED)
                }
            }
        }

        OfflineAiJobQueue.clearCompletedAndFailed(applicationContext)
        if (shouldRetry) Result.retry() else Result.success()
    }

    companion object {
        private const val TAG = "OfflineAiQueueWorker"
        private const val UNIQUE_WORK_NAME = "offline_ai_queue_sync"

        fun schedule(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val request = OneTimeWorkRequestBuilder<OfflineAiQueueWorker>()
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.KEEP,
                    request
                )
            }.onFailure { err ->
                Log.w(TAG, "Could not schedule OfflineAiQueueWorker", err)
            }
        }
    }
}
