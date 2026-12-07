package com.dsboly.assistant.memory

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dsboly.assistant.model.MemoryItem
import com.dsboly.assistant.model.VoicePersonality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.bolyDataStore by preferencesDataStore(name = "ds_boly_prefs")

class MemoryStore(private val context: Context) {

    companion object {
        private val KEY_VOICE = stringPreferencesKey("voice_personality")
        private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
        private val KEY_ALWAYS_READY = booleanPreferencesKey("always_ready_enabled")
        private val KEY_MEMORIES_JSON = stringPreferencesKey("memories_json")
    }

    val voicePersonalityFlow: Flow<VoicePersonality> = context.bolyDataStore.data.map { prefs ->
        val raw = prefs[KEY_VOICE] ?: VoicePersonality.SUMAIYA.name
        runCatching { VoicePersonality.valueOf(raw) }.getOrDefault(VoicePersonality.SUMAIYA)
    }

    val darkModeFlow: Flow<Boolean> = context.bolyDataStore.data.map { prefs ->
        prefs[KEY_DARK_MODE] ?: true
    }

    val alwaysReadyFlow: Flow<Boolean> = context.bolyDataStore.data.map { prefs ->
        prefs[KEY_ALWAYS_READY] ?: false
    }

    val memoriesFlow: Flow<List<MemoryItem>> = context.bolyDataStore.data.map { prefs ->
        decodeMemories(prefs[KEY_MEMORIES_JSON].orEmpty())
    }

    suspend fun setVoicePersonality(personality: VoicePersonality) {
        context.bolyDataStore.edit { it[KEY_VOICE] = personality.name }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.bolyDataStore.edit { it[KEY_DARK_MODE] = enabled }
    }

    suspend fun setAlwaysReady(enabled: Boolean) {
        context.bolyDataStore.edit { it[KEY_ALWAYS_READY] = enabled }
    }

    suspend fun saveMemory(key: String, value: String, currentMemories: List<MemoryItem>) {
        val cleanKey = key.trim()
        val cleanValue = value.trim()
        if (cleanKey.isEmpty() || cleanValue.isEmpty()) return

        val filtered = currentMemories.filterNot {
            it.key.equals(cleanKey, ignoreCase = true)
        }
        val updated = listOf(
            MemoryItem(
                id = "${System.currentTimeMillis()}_${cleanKey.hashCode()}",
                key = cleanKey,
                value = cleanValue
            )
        ) + filtered

        context.bolyDataStore.edit { prefs ->
            prefs[KEY_MEMORIES_JSON] = encodeMemories(updated)
        }
    }

    suspend fun deleteMemory(id: String, currentMemories: List<MemoryItem>) {
        val updated = currentMemories.filterNot { it.id == id }
        context.bolyDataStore.edit { prefs ->
            prefs[KEY_MEMORIES_JSON] = encodeMemories(updated)
        }
    }

    suspend fun clearAllMemories() {
        context.bolyDataStore.edit { prefs ->
            prefs[KEY_MEMORIES_JSON] = "[]"
        }
    }

    private fun encodeMemories(items: List<MemoryItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("key", item.key)
            obj.put("value", item.value)
            obj.put("createdAt", item.createdAt)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeMemories(raw: String): List<MemoryItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val key = obj.optString("key")
                    val value = obj.optString("value")
                    val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    if (id.isNotBlank() && key.isNotBlank() && value.isNotBlank()) {
                        add(MemoryItem(id = id, key = key, value = value, createdAt = createdAt))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

