package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentColor
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aireamDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aiream_preferences"
)

data class UserPreferences(
    val favoriteUrls: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.PURPLE,
    val lastStationUrl: String? = null,
    val lastStationName: String? = null
)

class PreferencesRepository(private val context: Context) {

    val preferencesFlow: Flow<UserPreferences> = context.aireamDataStore.data.map { prefs ->
        UserPreferences(
            favoriteUrls = prefs[KEY_FAVORITES] ?: emptySet(),
            themeMode = ThemeMode.fromKey(prefs[KEY_THEME_MODE]),
            accentColor = AccentColor.fromKey(prefs[KEY_ACCENT_COLOR]),
            lastStationUrl = prefs[KEY_LAST_STATION_URL],
            lastStationName = prefs[KEY_LAST_STATION_NAME]
        )
    }

    suspend fun toggleFavorite(streamUrl: String) {
        context.aireamDataStore.edit { prefs ->
            val current = prefs[KEY_FAVORITES] ?: emptySet()
            prefs[KEY_FAVORITES] = if (streamUrl in current) {
                current - streamUrl
            } else {
                current + streamUrl
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.aireamDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.key
        }
    }

    suspend fun setAccentColor(color: AccentColor) {
        context.aireamDataStore.edit { prefs ->
            prefs[KEY_ACCENT_COLOR] = color.key
        }
    }

    suspend fun saveLastStation(streamUrl: String, name: String) {
        context.aireamDataStore.edit { prefs ->
            prefs[KEY_LAST_STATION_URL] = streamUrl
            prefs[KEY_LAST_STATION_NAME] = name
        }
    }

    companion object {
        private val KEY_FAVORITES = stringSetPreferencesKey("favorite_stream_urls")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        private val KEY_LAST_STATION_URL = stringPreferencesKey("last_station_url")
        private val KEY_LAST_STATION_NAME = stringPreferencesKey("last_station_name")
    }
}
