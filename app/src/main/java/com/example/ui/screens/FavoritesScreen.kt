package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RadioPlaylist
import com.example.data.RadioStation
import com.example.playback.PlaybackStatus
import com.example.ui.components.AddStationsToPlaylistSheet
import com.example.ui.components.DeletePlaylistDialog
import com.example.ui.components.PlaylistNameDialog
import com.example.ui.components.StationRow

@Composable
fun FavoritesScreen(
    allStations: List<RadioStation>,
    favoriteStations: List<RadioStation>,
    favoriteUrls: Set<String>,
    playlists: List<RadioPlaylist>,
    activeStationUrl: String?,
    playbackStatus: PlaybackStatus,
    isOledMode: Boolean,
    bottomPadding: PaddingValues,
    onStationSelect: (RadioStation) -> Unit,
    onPlaylistStationSelect: (RadioStation, RadioPlaylist) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToPlaylist: (RadioStation) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onSetPlaylistStations: (String, Set<String>) -> Unit
) {
    // null means the built-in "Favoriler" list is selected
    var selectedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<RadioPlaylist?>(null) }
    var deleteTarget by remember { mutableStateOf<RadioPlaylist?>(null) }
    var bulkAddTarget by remember { mutableStateOf<RadioPlaylist?>(null) }

    // If the currently selected playlist was deleted, fall back to Favoriler
    LaunchedEffect(playlists, selectedPlaylistId) {
        if (selectedPlaylistId != null && playlists.none { it.id == selectedPlaylistId }) {
            selectedPlaylistId = null
        }
    }

    val selectedPlaylist = remember(playlists, selectedPlaylistId) {
        playlists.firstOrNull { it.id == selectedPlaylistId }
    }

    BackHandler(enabled = selectedPlaylist != null) {
        selectedPlaylistId = null
    }

    val stationMap = remember(allStations) {
        allStations.associateBy { it.streamUrl }
    }

    val displayedStations = remember(selectedPlaylist, favoriteStations, stationMap) {
        if (selectedPlaylist == null) {
            favoriteStations
        } else {
            selectedPlaylist.stationUrls.mapNotNull { stationMap[it] }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = selectedPlaylist?.name ?: stringResource(R.string.tab_favorites),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (displayedStations.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isOledMode) {
                        MaterialTheme.colorScheme.surfaceContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = stringResource(R.string.stations_count_format, displayedStations.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Horizontal playlist switcher chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("playlist_chip_row"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "builtin_favorites") {
                FilterChip(
                    selected = selectedPlaylistId == null,
                    onClick = { selectedPlaylistId = null },
                    leadingIcon = {
                        Icon(
                            imageVector = if (selectedPlaylistId == null) {
                                Icons.Rounded.Favorite
                            } else {
                                Icons.Rounded.FavoriteBorder
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (favoriteStations.isNotEmpty()) {
                                "${stringResource(R.string.tab_favorites)} (${favoriteStations.size})"
                            } else {
                                stringResource(R.string.tab_favorites)
                            },
                            maxLines = 1
                        )
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("chip_favorites")
                )
            }

            items(items = playlists, key = { it.id }) { playlist ->
                val isSelected = selectedPlaylistId == playlist.id
                val validCount = remember(playlist.stationUrls, stationMap) {
                    playlist.stationUrls.count { it in stationMap }
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedPlaylistId = playlist.id },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (validCount > 0) "${playlist.name} ($validCount)" else playlist.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(),
                    modifier = Modifier.testTag("chip_playlist_${playlist.id}")
                )
            }

            item(key = "add_new_playlist") {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(
                        alpha = if (isOledMode) 0.5f else 0.85f
                    ),
                    border = if (isOledMode) {
                        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { showCreateDialog = true }
                        .testTag("chip_new_playlist")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.playlist_new),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Action toolbar for active custom playlist
        if (selectedPlaylist != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (displayedStations.isNotEmpty()) {
                        FilledTonalIconButton(
                            onClick = { onPlaylistStationSelect(displayedStations.first(), selectedPlaylist) },
                            modifier = Modifier.testTag("playlist_play_all")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.playlist_play)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isOledMode) {
                            MaterialTheme.colorScheme.surfaceContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (isOledMode) {
                            BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { bulkAddTarget = selectedPlaylist }
                            .testTag("playlist_add_stations_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.playlist_add_stations),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { renameTarget = selectedPlaylist },
                        modifier = Modifier.testTag("playlist_rename_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.playlist_rename),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { deleteTarget = selectedPlaylist },
                        modifier = Modifier.testTag("playlist_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.playlist_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Content area
        if (displayedStations.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 36.dp)
                    .padding(bottom = bottomPadding.calculateBottomPadding()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (selectedPlaylist == null) {
                                Icons.Rounded.FavoriteBorder
                            } else {
                                Icons.AutoMirrored.Rounded.QueueMusic
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(
                        if (selectedPlaylist == null) {
                            R.string.favorites_empty_title
                        } else {
                            R.string.playlist_empty_title
                        }
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        if (selectedPlaylist == null) {
                            R.string.favorites_empty_subtitle
                        } else {
                            R.string.playlist_empty_subtitle
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (selectedPlaylist != null) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { bulkAddTarget = selectedPlaylist },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("empty_playlist_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.playlist_add_stations))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("favorites_list"),
                contentPadding = PaddingValues(
                    top = 4.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 16.dp
                )
            ) {
                items(
                    items = displayedStations,
                    key = { "${selectedPlaylistId ?: "fav"}_${it.streamUrl}" }
                ) { station ->
                    StationRow(
                        station = station,
                        isActive = station.streamUrl == activeStationUrl,
                        playbackStatus = playbackStatus,
                        isFavorite = station.streamUrl in favoriteUrls,
                        isOledMode = isOledMode,
                        onSelect = {
                            if (selectedPlaylist == null) {
                                onStationSelect(station)
                            } else {
                                onPlaylistStationSelect(station, selectedPlaylist)
                            }
                        },
                        onToggleFavorite = { onToggleFavorite(station.streamUrl) },
                        onAddToPlaylist = { onAddToPlaylist(station) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistNameDialog(
            titleRes = R.string.playlist_create_title,
            confirmRes = R.string.playlist_create,
            onConfirm = { newName ->
                onCreatePlaylist(newName)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    renameTarget?.let { target ->
        PlaylistNameDialog(
            titleRes = R.string.playlist_rename_title,
            confirmRes = R.string.playlist_save,
            initialName = target.name,
            onConfirm = { newName ->
                onRenamePlaylist(target.id, newName)
                renameTarget = null
            },
            onDismiss = { renameTarget = null }
        )
    }

    deleteTarget?.let { target ->
        DeletePlaylistDialog(
            playlistName = target.name,
            onConfirm = {
                onDeletePlaylist(target.id)
                if (selectedPlaylistId == target.id) selectedPlaylistId = null
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    bulkAddTarget?.let { target ->
        AddStationsToPlaylistSheet(
            playlist = target,
            allStations = allStations,
            isOledMode = isOledMode,
            onSave = { urls ->
                onSetPlaylistStations(target.id, urls)
            },
            onDismiss = { bulkAddTarget = null }
        )
    }
}
