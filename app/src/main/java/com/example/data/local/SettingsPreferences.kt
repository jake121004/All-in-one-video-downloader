package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aio_downloader_prefs"
)

class SettingsPreferences(private val context: Context) {

    companion object {
        const val DEFAULT_COBALT_ENDPOINT = "https://api.cobalt.tools/"
        private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
        private val KEY_LANGUAGE = stringPreferencesKey("app_language")
        private val KEY_API_ENDPOINT = stringPreferencesKey("api_endpoint")
    }

    val isDarkMode: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[KEY_DARK_MODE] ?: false
    }

    val language: Flow<AppLanguage> = context.settingsDataStore.data.map { prefs ->
        when (prefs[KEY_LANGUAGE]) {
            AppLanguage.MM.code -> AppLanguage.MM
            else -> AppLanguage.EN
        }
    }

    val apiEndpoint: Flow<String> = context.settingsDataStore.data.map { prefs ->
        prefs[KEY_API_ENDPOINT]?.takeIf { it.isNotBlank() } ?: DEFAULT_COBALT_ENDPOINT
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_DARK_MODE] = enabled
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.code
        }
    }

    suspend fun setApiEndpoint(endpoint: String) {
        val normalized = endpoint.trim().ifBlank { DEFAULT_COBALT_ENDPOINT }
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_API_ENDPOINT] = normalized
        }
    }
}
