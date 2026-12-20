package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

class ToolsPreferencesStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _pinnedToolIds = MutableStateFlow(loadList(KEY_PINNED))
    val pinnedToolIds: StateFlow<List<String>> = _pinnedToolIds.asStateFlow()

    private val _recentToolIds = MutableStateFlow(loadList(KEY_RECENT))
    val recentToolIds: StateFlow<List<String>> = _recentToolIds.asStateFlow()

    private val _recentDocIds = MutableStateFlow(loadLongList(KEY_RECENT_DOCS))
    val recentDocIds: StateFlow<List<Long>> = _recentDocIds.asStateFlow()

    private fun loadList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i, "").trim()
                    if (v.isNotEmpty() && !contains(v)) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun loadLongList(key: String): List<Long> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val id = arr.optLong(i, -1L)
                    if (id > 0L && !contains(id)) add(id)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveList(key: String, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun saveLongList(key: String, list: List<Long>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun togglePinnedTool(toolId: String): Boolean {
        val clean = toolId.trim()
        if (clean.isEmpty()) return false
        val current = _pinnedToolIds.value.toMutableList()
        val nowPinned = if (clean in current) {
            current.remove(clean)
            false
        } else {
            current.add(0, clean)
            if (current.size > MAX_PINNED) {
                while (current.size > MAX_PINNED) current.removeAt(current.lastIndex)
            }
            true
        }
        val immutable = current.toList()
        _pinnedToolIds.value = immutable
        saveList(KEY_PINNED, immutable)
        return nowPinned
    }

    fun recordToolUsage(toolId: String) {
        val clean = toolId.trim()
        if (clean.isEmpty()) return
        val updated = buildList {
            add(clean)
            _recentToolIds.value.forEach { existing ->
                if (existing != clean && size < MAX_RECENT) add(existing)
            }
        }
        _recentToolIds.value = updated
        saveList(KEY_RECENT, updated)
    }

    fun clearRecentTools() {
        _recentToolIds.value = emptyList()
        saveList(KEY_RECENT, emptyList())
    }

    fun recordDocumentOpened(docId: Long) {
        if (docId <= 0L) return
        val updated = buildList {
            add(docId)
            _recentDocIds.value.forEach { existing ->
                if (existing != docId && size < MAX_RECENT) add(existing)
            }
        }
        _recentDocIds.value = updated
        saveLongList(KEY_RECENT_DOCS, updated)
    }

    fun clearRecentDocuments() {
        _recentDocIds.value = emptyList()
        saveLongList(KEY_RECENT_DOCS, emptyList())
    }

    companion object {
        private const val PREFS_NAME = "docscanner_tools_prefs"
        private const val KEY_PINNED = "pinned_tool_ids"
        private const val KEY_RECENT = "recent_tool_ids"
        private const val KEY_RECENT_DOCS = "recent_doc_ids"
        private const val MAX_PINNED = 10
        private const val MAX_RECENT = 8
    }
}
