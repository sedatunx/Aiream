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
import java.util.UUID

private val Context.aireamDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aiream_preferences"
)

data class UserPreferences(
    val favoriteUrls: Set<String> = emptySet(),
    val playlists: List<RadioPlaylist> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.AIREAM,
    val lastStationUrl: String? = null,
    val lastStationName: String? = null
)

class PreferencesRepository(private val context: Context) {

    val preferencesFlow: Flow<UserPreferences> = context.aireamDataStore.data.map { prefs ->
        UserPreferences(
            favoriteUrls = prefs[KEY_FAVORITES] ?: emptySet(),
            playlists = PlaylistCodec.decode(prefs[KEY_PLAYLISTS]),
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

    suspend fun createPlaylist(name: String, initialStationUrl: String? = null): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val id = UUID.randomUUID().toString()
        context.aireamDataStore.edit { prefs ->
            val current = PlaylistCodec.decode(prefs[KEY_PLAYLISTS])
            val initialUrls = if (initialStationUrl.isNullOrBlank()) emptyList() else listOf(initialStationUrl)
            val updated = current + RadioPlaylist(id = id, name = trimmed, stationUrls = initialUrls)
            prefs[KEY_PLAYLISTS] = PlaylistCodec.encode(updated)
        }
        return id
    }

    suspend fun renamePlaylist(playlistId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        context.aireamDataStore.edit { prefs ->
            val current = PlaylistCodec.decode(prefs[KEY_PLAYLISTS])
            val updated = current.map { playlist ->
                if (playlist.id == playlistId) playlist.copy(name = trimmed) else playlist
            }
            prefs[KEY_PLAYLISTS] = PlaylistCodec.encode(updated)
        }
    }

    suspend fun deletePlaylist(playlistId: String) {
        context.aireamDataStore.edit { prefs ->
            val current = PlaylistCodec.decode(prefs[KEY_PLAYLISTS])
            val updated = current.filterNot { it.id == playlistId }
            prefs[KEY_PLAYLISTS] = PlaylistCodec.encode(updated)
        }
    }

    suspend fun setStationPlaylists(streamUrl: String, selectedPlaylistIds: Set<String>) {
        context.aireamDataStore.edit { prefs ->
            val current = PlaylistCodec.decode(prefs[KEY_PLAYLISTS])
            val updated = current.map { playlist ->
                val shouldContain = playlist.id in selectedPlaylistIds
                val alreadyContains = streamUrl in playlist.stationUrls
                when {
                    shouldContain && !alreadyContains ->
                        playlist.copy(stationUrls = playlist.stationUrls + streamUrl)
                    !shouldContain && alreadyContains ->
                        playlist.copy(stationUrls = playlist.stationUrls.filterNot { it == streamUrl })
                    else -> playlist
                }
            }
            prefs[KEY_PLAYLISTS] = PlaylistCodec.encode(updated)
        }
    }

    suspend fun setPlaylistStations(playlistId: String, stationUrls: Set<String>) {
        context.aireamDataStore.edit { prefs ->
            val current = PlaylistCodec.decode(prefs[KEY_PLAYLISTS])
            val updated = current.map { playlist ->
                if (playlist.id == playlistId) {
                    val kept = playlist.stationUrls.filter { it in stationUrls }
                    val added = stationUrls.filterNot { it in kept }
                    playlist.copy(stationUrls = kept + added)
                } else {
                    playlist
                }
            }
            prefs[KEY_PLAYLISTS] = PlaylistCodec.encode(updated)
        }
    }

    suspend fun removeStationFromPlaylist(playlistId: String, streamUrl: String) {
        context.aireamDataStore.edit { prefs ->
            val current = PlaylistCodec.decode(prefs[KEY_PLAYLISTS])
            val updated = current.map { playlist ->
                if (playlist.id == playlistId) {
                    playlist.copy(stationUrls = playlist.stationUrls.filterNot { it == streamUrl })
                } else {
                    playlist
                }
            }
            prefs[KEY_PLAYLISTS] = PlaylistCodec.encode(updated)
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
        private val KEY_PLAYLISTS = stringPreferencesKey("custom_playlists_json")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        private val KEY_LAST_STATION_URL = stringPreferencesKey("last_station_url")
        private val KEY_LAST_STATION_NAME = stringPreferencesKey("last_station_name")
    }
}
