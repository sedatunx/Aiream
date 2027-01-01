package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.RadioPlaylist
import com.example.data.RadioStation
import com.example.data.StationRepository
import com.example.data.UserPreferences
import com.example.data.normalizeTurkish
import com.example.playback.PlaybackControllerManager
import com.example.playback.PlaybackSnapshot
import com.example.playback.QueueSource
import com.example.ui.theme.AccentColor
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AireamUiState(
    val isLoading: Boolean = true,
    val allStations: List<RadioStation> = emptyList(),
    val filteredStations: List<RadioStation> = emptyList(),
    val favoriteStations: List<RadioStation> = emptyList(),
    val searchQuery: String = "",
    val preferences: UserPreferences = UserPreferences(),
    val playback: PlaybackSnapshot = PlaybackSnapshot()
)

class AireamViewModel(application: Application) : AndroidViewModel(application) {

    private val stationRepository = StationRepository(application)
    private val preferencesRepository = PreferencesRepository(application)
    private val playbackManager = PlaybackControllerManager(application)

    private val allStationsFlow = MutableStateFlow<List<RadioStation>>(emptyList())
    private val isLoadingFlow = MutableStateFlow(true)
    private val searchQueryFlow = MutableStateFlow("")

    val uiState: StateFlow<AireamUiState> = combine(
        allStationsFlow,
        isLoadingFlow,
        searchQueryFlow,
        preferencesRepository.preferencesFlow,
        playbackManager.state
    ) { all, loading, query, prefs, playback ->
        val trimmedQuery = normalizeTurkish(query.trim())
        val filtered = if (trimmedQuery.isEmpty()) {
            all
        } else {
            all.filter { it.normalizedName.contains(trimmedQuery) }
        }
        val favorites = all.filter { it.streamUrl in prefs.favoriteUrls }
        AireamUiState(
            isLoading = loading,
            allStations = all,
            filteredStations = filtered,
            favoriteStations = favorites,
            searchQuery = query,
            preferences = prefs,
            playback = playback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AireamUiState()
    )

    init {
        playbackManager.connect()
        viewModelScope.launch {
            val loaded = stationRepository.getStations()
            allStationsFlow.value = loaded
            isLoadingFlow.value = false

            // Seed last played station into UI state without auto-playing
            preferencesRepository.preferencesFlow.collect { prefs ->
                val lastUrl = prefs.lastStationUrl ?: return@collect
                val matched = loaded.firstOrNull { it.streamUrl == lastUrl }
                    ?: prefs.lastStationName?.let { RadioStation(name = it, streamUrl = lastUrl) }
                if (matched != null) {
                    playbackManager.seedLastStationIfIdle(matched)
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun playStation(station: RadioStation, fromTab: QueueSource) {
        val state = uiState.value
        val (queue, source) = when (fromTab) {
            QueueSource.FAVORITES -> state.favoriteStations to QueueSource.FAVORITES
            QueueSource.SEARCH -> state.filteredStations to QueueSource.SEARCH
            QueueSource.PLAYLIST -> state.allStations to QueueSource.ALL
            QueueSource.ALL -> {
                if (state.searchQuery.isNotBlank()) {
                    state.filteredStations to QueueSource.SEARCH
                } else {
                    state.allStations to QueueSource.ALL
                }
            }
        }
        playbackManager.playFromQueue(station, queue, source)
    }

    fun playFromPlaylist(station: RadioStation, playlist: RadioPlaylist) {
        val stationMap = uiState.value.allStations.associateBy { it.streamUrl }
        val playlistStations = playlist.stationUrls.mapNotNull { stationMap[it] }
        if (playlistStations.isEmpty()) return
        playbackManager.playFromQueue(
            station = station,
            queue = playlistStations,
            source = QueueSource.PLAYLIST,
            queueLabel = playlist.name
        )
    }

    fun togglePlayPause() {
        val state = uiState.value
        playbackManager.togglePlayPause(
            fallbackQueue = state.allStations,
            fallbackSource = QueueSource.ALL
        )
    }

    fun skipNext() {
        playbackManager.skipNext()
    }

    fun skipPrevious() {
        playbackManager.skipPrevious()
    }

    fun toggleFavorite(streamUrl: String) {
        viewModelScope.launch {
            preferencesRepository.toggleFavorite(streamUrl)
        }
    }

    fun createPlaylist(name: String, initialStationUrl: String? = null) {
        viewModelScope.launch {
            preferencesRepository.createPlaylist(name, initialStationUrl)
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch {
            preferencesRepository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            preferencesRepository.deletePlaylist(playlistId)
        }
    }

    fun setStationPlaylists(streamUrl: String, selectedPlaylistIds: Set<String>) {
        viewModelScope.launch {
            preferencesRepository.setStationPlaylists(streamUrl, selectedPlaylistIds)
        }
    }

    fun setPlaylistStations(playlistId: String, stationUrls: Set<String>) {
        viewModelScope.launch {
            preferencesRepository.setPlaylistStations(playlistId, stationUrls)
        }
    }

    fun removeStationFromPlaylist(playlistId: String, streamUrl: String) {
        viewModelScope.launch {
            preferencesRepository.removeStationFromPlaylist(playlistId, streamUrl)
        }
    }

    fun setSleepTimer(minutes: Int) {
        playbackManager.setSleepTimer(minutes)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setAccentColor(color: AccentColor) {
        viewModelScope.launch {
            preferencesRepository.setAccentColor(color)
        }
    }

    override fun onCleared() {
        playbackManager.release()
        super.onCleared()
    }
}
