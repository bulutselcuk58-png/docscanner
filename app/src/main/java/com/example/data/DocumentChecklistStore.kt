package com.example.data

import android.content.Context
import com.example.core.CrashGuard
import com.example.scanner.DocumentChecklistItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Lightweight persistent store for per-document checklists / action items.
 * Stored as JSON in SharedPreferences so existing Room schemas stay untouched.
 */
class DocumentChecklistStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _allChecklists = MutableStateFlow(loadAll())
    val allChecklists: StateFlow<Map<Long, List<DocumentChecklistItem>>> = _allChecklists.asStateFlow()

    fun itemsFor(docId: Long): List<DocumentChecklistItem> = _allChecklists.value[docId].orEmpty()

    fun addItem(docId: Long, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val current = itemsFor(docId).toMutableList()
        current.add(
            DocumentChecklistItem(
                id = UUID.randomUUID().toString().take(10),
                text = clean,
                isDone = false
            )
        )
        saveDocList(docId, current)
    }

    fun addItemsBatch(docId: Long, texts: List<String>): Int {
        val current = itemsFor(docId).toMutableList()
        val existingLower = current.map { it.text.trim().lowercase() }.toSet()
        var added = 0
        for (raw in texts) {
            val clean = raw.trim()
            if (clean.isEmpty()) continue
            if (clean.lowercase() in existingLower) continue
            current.add(
                DocumentChecklistItem(
                    id = UUID.randomUUID().toString().take(10),
                    text = clean,
                    isDone = false
                )
            )
            added++
        }
        if (added > 0) saveDocList(docId, current)
        return added
    }

    fun toggleItem(docId: Long, itemId: String) {
        val updated = itemsFor(docId).map { item ->
            if (item.id == itemId) item.copy(isDone = !item.isDone) else item
        }
        saveDocList(docId, updated)
    }

    fun deleteItem(docId: Long, itemId: String) {
        val updated = itemsFor(docId).filterNot { it.id == itemId }
        saveDocList(docId, updated)
    }

    fun clearCompleted(docId: Long) {
        val updated = itemsFor(docId).filterNot { it.isDone }
        saveDocList(docId, updated)
    }

    fun clearAllForDocument(docId: Long) {
        saveDocList(docId, emptyList())
    }

    private fun saveDocList(docId: Long, items: List<DocumentChecklistItem>) {
        val nextMap = _allChecklists.value.toMutableMap()
        if (items.isEmpty()) {
            nextMap.remove(docId)
            prefs.edit().remove(keyFor(docId)).apply()
        } else {
            nextMap[docId] = items
            runCatching {
                val arr = JSONArray()
                items.forEach { item ->
                    arr.put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("isDone", item.isDone)
                            put("createdAt", item.createdAt)
                        }
                    )
                }
                prefs.edit().putString(keyFor(docId), arr.toString()).apply()
            }.onFailure { err ->
                CrashGuard.recordException(appContext, "Belge Kontrol Listesi Kaydetme", err)
            }
        }
        _allChecklists.value = nextMap
    }

    private fun loadAll(): Map<Long, List<DocumentChecklistItem>> {
        val result = mutableMapOf<Long, List<DocumentChecklistItem>>()
        prefs.all.forEach { (key, value) ->
            if (!key.startsWith(KEY_PREFIX)) return@forEach
            val docId = key.removePrefix(KEY_PREFIX).toLongOrNull() ?: return@forEach
            val jsonStr = value as? String ?: return@forEach
            runCatching {
                val arr = JSONArray(jsonStr)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id", "").trim()
                        val text = o.optString("text", "").trim()
                        if (id.isNotEmpty() && text.isNotEmpty()) {
                            add(
                                DocumentChecklistItem(
                                    id = id,
                                    text = text,
                                    isDone = o.optBoolean("isDone", false),
                                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                }
                if (list.isNotEmpty()) result[docId] = list
            }.onFailure { err ->
                CrashGuard.recordException(appContext, "Belge Kontrol Listesi Okuma", err)
            }
        }
        return result
    }

    private fun keyFor(docId: Long) = "$KEY_PREFIX$docId"

    companion object {
        private const val PREFS_NAME = "docscanner_checklists"
        private const val KEY_PREFIX = "doc_"
    }
}
