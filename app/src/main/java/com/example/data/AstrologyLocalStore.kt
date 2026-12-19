package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AstroHistoryCategory {
    SAMVAD,
    KUNDALI,
    SERVICE
}

data class SavedKundaliEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val gender: String,
    val birthDate: String,
    val birthTime: String,
    val birthPlace: String,
    val rashi: String = "",
    val gotra: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class AstroHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val category: AstroHistoryCategory,
    val titleHi: String,
    val titleEn: String,
    val subtitleHi: String,
    val subtitleEn: String,
    val statusHi: String = "",
    val statusEn: String = "",
    val detail: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

object AstrologyLocalStore {
    private const val PREFS_NAME = "sanatanam_astrology_store"
    private const val KEY_KUNDALIS = "saved_kundalis_json"
    private const val KEY_HISTORY = "astro_history_json"
    private const val MAX_HISTORY_ITEMS = 120

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadKundalis(context: Context): List<SavedKundaliEntry> {
        val raw = prefs(context).getString(KEY_KUNDALIS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim()
                    if (name.isBlank()) continue
                    add(
                        SavedKundaliEntry(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = name,
                            gender = o.optString("gender", "पुरुष"),
                            birthDate = o.optString("birthDate"),
                            birthTime = o.optString("birthTime"),
                            birthPlace = o.optString("birthPlace"),
                            rashi = o.optString("rashi"),
                            gotra = o.optString("gotra"),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveKundali(context: Context, entry: SavedKundaliEntry): List<SavedKundaliEntry> {
        val current = loadKundalis(context).toMutableList()
        val existingIdx = current.indexOfFirst { it.id == entry.id }
        if (existingIdx >= 0) {
            current[existingIdx] = entry
        } else {
            current.add(0, entry)
        }
        persistKundalis(context, current)
        return current.sortedByDescending { it.createdAtMs }
    }

    fun deleteKundali(context: Context, id: String): List<SavedKundaliEntry> {
        val updated = loadKundalis(context).filterNot { it.id == id }
        persistKundalis(context, updated)
        return updated
    }

    private fun persistKundalis(context: Context, items: List<SavedKundaliEntry>) {
        val arr = JSONArray()
        items.forEach { k ->
            arr.put(
                JSONObject().apply {
                    put("id", k.id)
                    put("name", k.name)
                    put("gender", k.gender)
                    put("birthDate", k.birthDate)
                    put("birthTime", k.birthTime)
                    put("birthPlace", k.birthPlace)
                    put("rashi", k.rashi)
                    put("gotra", k.gotra)
                    put("createdAtMs", k.createdAtMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_KUNDALIS, arr.toString()).apply()
    }

    fun loadHistory(context: Context): List<AstroHistoryEntry> {
        val raw = prefs(context).getString(KEY_HISTORY, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val catName = o.optString("category", AstroHistoryCategory.SERVICE.name)
                    val category = runCatching { AstroHistoryCategory.valueOf(catName) }
                        .getOrDefault(AstroHistoryCategory.SERVICE)
                    add(
                        AstroHistoryEntry(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            category = category,
                            titleHi = o.optString("titleHi"),
                            titleEn = o.optString("titleEn"),
                            subtitleHi = o.optString("subtitleHi"),
                            subtitleEn = o.optString("subtitleEn"),
                            statusHi = o.optString("statusHi"),
                            statusEn = o.optString("statusEn"),
                            detail = o.optString("detail"),
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.timestampMs }
        }.getOrDefault(emptyList())
    }

    fun addHistoryEntry(context: Context, entry: AstroHistoryEntry): List<AstroHistoryEntry> {
        val updated = (listOf(entry) + loadHistory(context)).take(MAX_HISTORY_ITEMS)
        persistHistory(context, updated)
        return updated
    }

    fun deleteHistoryEntry(context: Context, id: String): List<AstroHistoryEntry> {
        val updated = loadHistory(context).filterNot { it.id == id }
        persistHistory(context, updated)
        return updated
    }

    fun clearHistory(context: Context): List<AstroHistoryEntry> {
        prefs(context).edit().remove(KEY_HISTORY).apply()
        return emptyList()
    }

    private fun persistHistory(context: Context, items: List<AstroHistoryEntry>) {
        val arr = JSONArray()
        items.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("category", h.category.name)
                    put("titleHi", h.titleHi)
                    put("titleEn", h.titleEn)
                    put("subtitleHi", h.subtitleHi)
                    put("subtitleEn", h.subtitleEn)
                    put("statusHi", h.statusHi)
                    put("statusEn", h.statusEn)
                    put("detail", h.detail)
                    put("timestampMs", h.timestampMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_HISTORY, arr.toString()).apply()
    }
}
