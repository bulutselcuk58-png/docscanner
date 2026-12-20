package com.example.data

import android.content.Context
import com.example.scanner.DocumentWorkflowStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight persistent store for per-document workflow status labels
 * (Bekliyor, Onaylandı, Ödendi, İptal/Ret, Arşivlendi) without Room schema changes.
 */
class DocumentStatusStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _allStatuses = MutableStateFlow(loadAll())
    val allStatuses: StateFlow<Map<Long, DocumentWorkflowStatus>> = _allStatuses.asStateFlow()

    fun statusFor(docId: Long): DocumentWorkflowStatus = _allStatuses.value[docId] ?: DocumentWorkflowStatus.NONE

    fun setStatus(docId: Long, status: DocumentWorkflowStatus) {
        setStatusBatch(setOf(docId), status)
    }

    fun setStatusBatch(docIds: Set<Long>, status: DocumentWorkflowStatus) {
        if (docIds.isEmpty()) return
        val next = _allStatuses.value.toMutableMap()
        val editor = prefs.edit()
        docIds.forEach { docId ->
            if (status == DocumentWorkflowStatus.NONE) {
                next.remove(docId)
                editor.remove(keyFor(docId))
            } else {
                next[docId] = status
                editor.putString(keyFor(docId), status.key)
            }
        }
        editor.apply()
        _allStatuses.value = next
    }

    private fun loadAll(): Map<Long, DocumentWorkflowStatus> {
        val map = mutableMapOf<Long, DocumentWorkflowStatus>()
        prefs.all.forEach { (key, value) ->
            if (!key.startsWith(KEY_PREFIX)) return@forEach
            val docId = key.removePrefix(KEY_PREFIX).toLongOrNull() ?: return@forEach
            val raw = value as? String ?: return@forEach
            val st = DocumentWorkflowStatus.fromKey(raw)
            if (st != DocumentWorkflowStatus.NONE) {
                map[docId] = st
            }
        }
        return map
    }

    private fun keyFor(docId: Long) = "$KEY_PREFIX$docId"

    companion object {
        private const val PREFS_NAME = "docscanner_statuses"
        private const val KEY_PREFIX = "status_"
    }
}
