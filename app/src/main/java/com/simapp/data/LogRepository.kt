package com.simapp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.simapp.model.SyncLogEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.logStore by preferencesDataStore(name = "sync_logs")

class LogRepository(private val context: Context) {

    companion object {
        private val LOG_ENTRIES = stringPreferencesKey("log_entries")
    }

    val logs: Flow<List<SyncLogEntry>> = context.logStore.data.map { prefs ->
        val raw = prefs[LOG_ENTRIES] ?: "[]"
        try {
            parseLogs(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun addLog(entry: SyncLogEntry) {
        context.logStore.edit { prefs ->
            val raw = prefs[LOG_ENTRIES] ?: "[]"
            val entries = try {
                parseLogs(raw).toMutableList()
            } catch (_: Exception) {
                mutableListOf()
            }
            entries.add(entry)
            prefs[LOG_ENTRIES] = encodeLogs(entries)
        }
    }

    private fun parseLogs(raw: String): List<SyncLogEntry> {
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            SyncLogEntry(
                id = obj.getLong("id"),
                senders = (0 until obj.getJSONArray("senders").length())
                    .map { obj.getJSONArray("senders").getString(it) },
                messageCount = obj.getInt("messageCount"),
                success = obj.getBoolean("success"),
                errorMessage = if (obj.has("errorMessage")) obj.getString("errorMessage") else null,
                timestamp = obj.getLong("timestamp")
            )
        }
    }

    private fun encodeLogs(entries: List<SyncLogEntry>): String {
        val arr = JSONArray()
        entries.forEach { entry ->
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("senders", JSONArray(entry.senders))
            obj.put("messageCount", entry.messageCount)
            obj.put("success", entry.success)
            if (entry.errorMessage != null) obj.put("errorMessage", entry.errorMessage)
            else obj.put("errorMessage", JSONObject.NULL)
            obj.put("timestamp", entry.timestamp)
            arr.put(obj)
        }
        return arr.toString()
    }
}
