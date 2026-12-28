package com.example.data

import android.content.Context
import com.example.core.CrashGuard
import com.example.scanner.CaptureMode
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.ScanFilter
import com.example.scanner.ScanWorkflowPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class WorkflowPresetsStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _presets = MutableStateFlow(loadPresets())
    val presets: StateFlow<List<ScanWorkflowPreset>> = _presets.asStateFlow()

    private fun loadPresets(): List<ScanWorkflowPreset> {
        val raw = prefs.getString(KEY_PRESETS, null) ?: return defaultPresets()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("name", "").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    val folderRaw = o.optLong("targetFolderId", -1L)
                    add(
                        ScanWorkflowPreset(
                            id = id,
                            name = name,
                            subtitle = o.optString("subtitle", ""),
                            captureMode = runCatching {
                                CaptureMode.valueOf(o.optString("captureMode", CaptureMode.SINGLE.name))
                            }.getOrDefault(CaptureMode.SINGLE),
                            defaultFilter = runCatching {
                                ScanFilter.valueOf(o.optString("defaultFilter", ScanFilter.VIVID.name))
                            }.getOrDefault(ScanFilter.VIVID),
                            targetCategory = DocumentCategory.fromKey(o.optString("targetCategory", DocumentCategory.OTHER.key)),
                            targetStatus = DocumentWorkflowStatus.fromKey(o.optString("targetStatus", DocumentWorkflowStatus.NONE.key)),
                            targetFolderId = folderRaw.takeIf { it > 0L },
                            autoTag = o.optString("autoTag", ""),
                            accentColorArgb = o.optLong("accentColorArgb", 0xFF0F766E),
                            isBuiltIn = o.optBoolean("isBuiltIn", false)
                        )
                    )
                }
            }
            if (parsed.isEmpty()) defaultPresets() else parsed
        }.onFailure { err ->
            CrashGuard.recordException(appContext, "İş Akışı Ön Ayarları Okuma", err)
        }.getOrElse { defaultPresets() }
    }

    private fun savePresets(list: List<ScanWorkflowPreset>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { p ->
                arr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("subtitle", p.subtitle)
                        put("captureMode", p.captureMode.name)
                        put("defaultFilter", p.defaultFilter.name)
                        put("targetCategory", p.targetCategory.key)
                        put("targetStatus", p.targetStatus.key)
                        put("targetFolderId", p.targetFolderId ?: -1L)
                        put("autoTag", p.autoTag)
                        put("accentColorArgb", p.accentColorArgb)
                        put("isBuiltIn", p.isBuiltIn)
                    }
                )
            }
            prefs.edit().putString(KEY_PRESETS, arr.toString()).apply()
        }.onFailure { err ->
            CrashGuard.recordException(appContext, "İş Akışı Ön Ayarları Kaydetme", err)
        }
    }

    fun savePreset(preset: ScanWorkflowPreset) {
        val clean = preset.copy(
            name = preset.name.trim().take(36),
            subtitle = preset.subtitle.trim().take(60),
            autoTag = preset.autoTag.trim().take(28)
        )
        if (clean.name.isEmpty()) return
        val current = _presets.value.toMutableList()
        val idx = current.indexOfFirst { it.id == clean.id }
        if (idx >= 0) {
            current[idx] = clean
        } else {
            current.add(0, clean)
        }
        val next = current.take(MAX_PRESETS)
        _presets.value = next
        savePresets(next)
    }

    fun deletePreset(id: String) {
        val next = _presets.value.filterNot { it.id == id }
        _presets.value = next
        savePresets(next)
    }

    fun restoreDefaults() {
        val defs = defaultPresets()
        _presets.value = defs
        savePresets(defs)
    }

    companion object {
        private const val PREFS_NAME = "docscanner_workflow_presets"
        private const val KEY_PRESETS = "presets_json"
        private const val MAX_PRESETS = 12

        fun defaultPresets(): List<ScanWorkflowPreset> = listOf(
            ScanWorkflowPreset(
                id = "wf_invoice_bw",
                name = "Hızlı Fatura Arşivi",
                subtitle = "Tekli • Siyah-Beyaz • Ödendi",
                captureMode = CaptureMode.SINGLE,
                defaultFilter = ScanFilter.BW,
                targetCategory = DocumentCategory.INVOICE,
                targetStatus = DocumentWorkflowStatus.PAID,
                autoTag = "Fatura",
                accentColorArgb = 0xFFD97706,
                isBuiltIn = true
            ),
            ScanWorkflowPreset(
                id = "wf_contract_batch",
                name = "Sözleşme Paketi",
                subtitle = "Çoklu • Belge+ • Bekliyor",
                captureMode = CaptureMode.BATCH,
                defaultFilter = ScanFilter.VIVID,
                targetCategory = DocumentCategory.CONTRACT,
                targetStatus = DocumentWorkflowStatus.PENDING,
                autoTag = "Sözleşme",
                accentColorArgb = 0xFF4F46E5,
                isBuiltIn = true
            ),
            ScanWorkflowPreset(
                id = "wf_id_card_a4",
                name = "Kimlik Çift Yön A4",
                subtitle = "Kimlik • Otomatik Renk • Arşiv",
                captureMode = CaptureMode.ID,
                defaultFilter = ScanFilter.AUTO,
                targetCategory = DocumentCategory.ID,
                targetStatus = DocumentWorkflowStatus.ARCHIVED,
                autoTag = "Kimlik",
                accentColorArgb = 0xFF0284C7,
                isBuiltIn = true
            )
        )
    }
}
