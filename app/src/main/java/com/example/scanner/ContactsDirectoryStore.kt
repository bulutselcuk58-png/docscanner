package com.example.scanner

import android.content.Context
import android.util.Log
import com.example.core.CrashGuard
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class SavedContactRecord(
    val id: String = UUID.randomUUID().toString(),
    val fullName: String,
    val company: String = "",
    val role: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

object ContactsDirectoryStore {
    private const val TAG = "ContactsDirStore"
    private const val FILE_NAME = "saved_contacts.json"

    private fun storeFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun loadAll(context: Context): List<SavedContactRecord> {
        val file = storeFile(context)
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val fullName = o.optString("fullName", "").trim()
                    if (fullName.isEmpty()) continue
                    add(
                        SavedContactRecord(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            fullName = fullName,
                            company = o.optString("company", "").trim(),
                            role = o.optString("role", "").trim(),
                            phone = o.optString("phone", "").trim(),
                            email = o.optString("email", "").trim(),
                            address = o.optString("address", "").trim(),
                            notes = o.optString("notes", "").trim(),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load contacts", e)
            CrashGuard.recordException(context, "Kişi Rehberi Okuma", e)
            emptyList()
        }
    }

    fun saveAll(context: Context, items: List<SavedContactRecord>) {
        try {
            val arr = JSONArray()
            items.take(500).forEach { c ->
                arr.put(JSONObject().apply {
                    put("id", c.id)
                    put("fullName", c.fullName)
                    put("company", c.company)
                    put("role", c.role)
                    put("phone", c.phone)
                    put("email", c.email)
                    put("address", c.address)
                    put("notes", c.notes)
                    put("createdAt", c.createdAt)
                })
            }
            storeFile(context).writeText(arr.toString(), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save contacts", e)
            CrashGuard.recordException(context, "Kişi Rehberi Kaydetme", e)
        }
    }
}
