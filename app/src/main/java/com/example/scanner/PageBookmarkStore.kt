package com.example.scanner

import android.content.Context
import android.util.Log
import com.example.core.CrashGuard
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persistent lightweight store mapping documentId -> set of bookmarked pageIds.
 */
object PageBookmarkStore {

    private const val TAG = "PageBookmarkStore"
    private const val FILE_NAME = "page_bookmarks.json"

    private fun storeFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun loadAll(context: Context): Map<Long, Set<Long>> {
        val file = storeFile(context)
        if (!file.exists()) return emptyMap()
        return try {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val docId = key.toLongOrNull() ?: continue
                    val arr = root.optJSONArray(key) ?: continue
                    val set = buildSet {
                        for (i in 0 until arr.length()) {
                            val pageId = arr.optLong(i, -1L)
                            if (pageId > 0L) add(pageId)
                        }
                    }
                    if (set.isNotEmpty()) put(docId, set)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load page bookmarks", e)
            CrashGuard.recordException(context, "Sayfa Yer İmleri Okuma", e)
            emptyMap()
        }
    }

    fun saveAll(context: Context, bookmarks: Map<Long, Set<Long>>) {
        try {
            val root = JSONObject()
            bookmarks.forEach { (docId, pageIds) ->
                if (pageIds.isNotEmpty()) {
                    val arr = JSONArray()
                    pageIds.forEach { arr.put(it) }
                    root.put(docId.toString(), arr)
                }
            }
            storeFile(context).writeText(root.toString(), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save page bookmarks", e)
            CrashGuard.recordException(context, "Sayfa Yer İmleri Kaydetme", e)
        }
    }
}
