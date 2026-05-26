package com.simapp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    companion object {
        private val LAST_SYNC_TS = stringPreferencesKey("last_sync_timestamp")
        private val SERVER_URL = stringPreferencesKey("server_url")
        private val API_TOKEN = stringPreferencesKey("api_token")
        private val SELECTED_SENDERS = stringSetPreferencesKey("selected_senders")
    }

    val serverUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[SERVER_URL] ?: ""
    }

    val apiToken: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[API_TOKEN] ?: ""
    }

    val selectedSenders: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[SELECTED_SENDERS] ?: emptySet()
    }

    val lastSyncTimestamp: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_SYNC_TS]?.toLongOrNull() ?: 0L
    }

    suspend fun saveServerUrl(url: String) {
        context.dataStore.edit { prefs ->
            prefs[SERVER_URL] = url
        }
    }

    suspend fun saveApiToken(token: String) {
        context.dataStore.edit { prefs ->
            prefs[API_TOKEN] = token
        }
    }

    suspend fun saveSelectedSenders(senders: Set<String>) {
        com.simapp.sms.SmsReceiver.cachedSelectedSenders = senders
        context.dataStore.edit { prefs ->
            prefs[SELECTED_SENDERS] = senders
        }
    }

    suspend fun saveLastSyncTimestamp(ts: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_SYNC_TS] = ts.toString()
        }
    }
}
