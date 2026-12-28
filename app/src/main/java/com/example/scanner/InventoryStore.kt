package com.example.scanner

import android.content.Context
import android.util.Log
import com.example.core.CrashGuard
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class InventoryItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val brandModel: String = "",
    val serialNumber: String = "",
    val purchaseDate: String = "",
    val warrantyEndDate: String = "",
    val priceText: String = "",
    val location: String = "Ev",
    val notes: String = "",
    val linkedDocId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

object InventoryStore {
    private const val TAG = "InventoryStore"
    private const val FILE_NAME = "inventory_items.json"

    private fun storeFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun loadAll(context: Context): List<InventoryItem> {
        val file = storeFile(context)
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name", "").trim()
                    if (name.isEmpty()) continue
                    add(
                        InventoryItem(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            name = name,
                            brandModel = o.optString("brandModel", "").trim(),
                            serialNumber = o.optString("serialNumber", "").trim(),
                            purchaseDate = o.optString("purchaseDate", "").trim(),
                            warrantyEndDate = o.optString("warrantyEndDate", "").trim(),
                            priceText = o.optString("priceText", "").trim(),
                            location = o.optString("location", "Ev").ifBlank { "Ev" },
                            notes = o.optString("notes", "").trim(),
                            linkedDocId = if (o.has("linkedDocId") && !o.isNull("linkedDocId")) o.optLong("linkedDocId") else null,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load inventory", e)
            CrashGuard.recordException(context, "Envanter Kayıtları Okuma", e)
            emptyList()
        }
    }

    fun saveAll(context: Context, items: List<InventoryItem>) {
        try {
            val arr = JSONArray()
            items.take(300).forEach { it ->
                arr.put(JSONObject().apply {
                    put("id", it.id)
                    put("name", it.name)
                    put("brandModel", it.brandModel)
                    put("serialNumber", it.serialNumber)
                    put("purchaseDate", it.purchaseDate)
                    put("warrantyEndDate", it.warrantyEndDate)
                    put("priceText", it.priceText)
                    put("location", it.location)
                    put("notes", it.notes)
                    if (it.linkedDocId != null) put("linkedDocId", it.linkedDocId)
                    put("createdAt", it.createdAt)
                })
            }
            storeFile(context).writeText(arr.toString(), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save inventory", e)
            CrashGuard.recordException(context, "Envanter Kayıtları Kaydetme", e)
        }
    }
}
