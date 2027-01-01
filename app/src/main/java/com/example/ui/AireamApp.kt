package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.RadioStation
import com.example.playback.QueueSource
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StationsScreen
import com.example.ui.theme.ThemeMode

private enum class AireamTab(
    val labelRes: Int,
    val selectedIcon: ImageVector?,
    val unselectedIcon: ImageVector?,
    val selectedDrawable: Int?,
    val unselectedDrawable: Int?,
    val tag: String
) {
    STATIONS(
        R.string.tab_stations,
        null,
        null,
        R.drawable.ic_stream_play_filled,
        R.drawable.ic_stream_play_outlined,
        "tab_stations"
    ),
    FAVORITES(
        R.string.tab_favorites,
        Icons.Rounded.Favorite,
        Icons.Outlined.FavoriteBorder,
        null,
        null,
        "tab_favorites"
    ),
    SETTINGS(
        R.string.tab_settings,
        Icons.Rounded.Settings,
        Icons.Outlined.Settings,
        null,
        null,
        "tab_settings"
    )
}

@Composable
private fun TabNavIcon(tab: AireamTab, selected: Boolean) {
    val label = stringResource(tab.labelRes)
    val drawableRes = if (selected) tab.selectedDrawable else tab.unselectedDrawable
    val vector = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (drawableRes != null) {
        Icon(
            painter = painterResource(drawableRes),
            contentDescription = label
        )
    } else if (vector != null) {
        Icon(
            imageVector = vector,
            contentDescription = label
        )
    }
}

@Composable
fun AireamApp(
    uiState: AireamUiState,
    viewModel: AireamViewModel
) {
    var selectedTab by rememberSaveable { mutableStateOf(AireamTab.STATIONS) }
    var isFullPlayerOpen by rememberSaveable { mutableStateOf(false) }
    var askedNotificationOnce by rememberSaveable { mutableStateOf(false) }
    var playlistTargetStation by remember { mutableStateOf<RadioStation?>(null) }

    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Playback works regardless of notification permission decision */ }
    )

    val ensureNotificationPermission: () -> Unit = remember(context) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationOnce) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    askedNotificationOnce = true
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    val isOled = uiState.preferences.themeMode == ThemeMode.OLED
    val hasMiniPlayer = uiState.playback.station != null

    val bottomChromeColor = if (isOled) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val screenBgColor = if (isOled) Color.Black else MaterialTheme.colorScheme.background

    Box(modifier = Modifier.fillMaxSize().background(screenBgColor)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bottomChromeColor)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    NavigationRail(
                        containerColor = bottomChromeColor,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        AireamTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = { TabNavIcon(tab = tab, selected = selected) },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(screenBgColor)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clipToBounds()
                        ) {
                            TabContent(
                                selectedTab = selectedTab,
                                uiState = uiState,
                                isOled = isOled,
                                bottomPadding = PaddingValues(0.dp),
                                viewModel = viewModel,
                                onBeforePlay = ensureNotificationPermission,
                                onAddToPlaylist = { playlistTargetStation = it }
                            )
                        }

                        if (hasMiniPlayer) {
                            Surface(
                                color = bottomChromeColor,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MiniPlayerBar(
                                    playback = uiState.playback,
                                    isOledMode = isOled,
                                    onOpenFullPlayer = { isFullPlayerOpen = true },
                                    onTogglePlayPause = {
                                        ensureNotificationPermission()
                                        viewModel.togglePlayPause()
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = screenBgColor,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        Surface(
                            color = bottomChromeColor,
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                if (hasMiniPlayer) {
                                    MiniPlayerBar(
                                        playback = uiState.playback,
                                        isOledMode = isOled,
                                        onOpenFullPlayer = { isFullPlayerOpen = true },
                                        onTogglePlayPause = {
                                            ensureNotificationPermission()
                                            viewModel.togglePlayPause()
                                        }
                                    )
                                }
                                NavigationBar(
                                    containerColor = bottomChromeColor,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets(0, 0, 0, 0)
                                ) {
                                    AireamTab.entries.forEach { tab ->
                                        val selected = selectedTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { selectedTab = tab },
                                            icon = { TabNavIcon(tab = tab, selected = selected) },
                                            label = {
                                                Text(
                                                    text = stringResource(tab.labelRes),
                                                    maxLines = 1
                                                )
                                            },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                            .clipToBounds()
                    ) {
                        TabContent(
                            selectedTab = selectedTab,
                            uiState = uiState,
                            isOled = isOled,
                            bottomPadding = PaddingValues(0.dp),
                            viewModel = viewModel,
                            onBeforePlay = ensureNotificationPermission,
                            onAddToPlaylist = { playlistTargetStation = it }
                        )
                    }
                }
            }
        }

        // Expressive full-screen now playing overlay
        AnimatedVisibility(
            visible = isFullPlayerOpen && uiState.playback.station != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            val currentUrl = uiState.playback.station?.streamUrl
            NowPlayingSheet(
                playback = uiState.playback,
                isFavorite = currentUrl != null && currentUrl in uiState.preferences.favoriteUrls,
                isOledMode = isOled,
                onDismiss = { isFullPlayerOpen = false },
                onTogglePlayPause = {
                    ensureNotificationPermission()
                    viewModel.togglePlayPause()
                },
                onPrevious = viewModel::skipPrevious,
                onNext = viewModel::skipNext,
                onToggleFavorite = {
                    if (currentUrl != null) viewModel.toggleFavorite(currentUrl)
                },
                onSetSleepTimer = viewModel::setSleepTimer
            )
        }

        playlistTargetStation?.let { station ->
            AddToPlaylistSheet(
                station = station,
                playlists = uiState.preferences.playlists,
                isOledMode = isOled,
                onSave = { selectedIds ->
                    viewModel.setStationPlaylists(station.streamUrl, selectedIds)
                },
                onCreatePlaylist = { name ->
                    viewModel.createPlaylist(name, initialStationUrl = station.streamUrl)
                },
                onDismiss = { playlistTargetStation = null }
            )
        }
    }
}

@Composable
private fun TabContent(
    selectedTab: AireamTab,
    uiState: AireamUiState,
    isOled: Boolean,
    bottomPadding: PaddingValues,
    viewModel: AireamViewModel,
    onBeforePlay: () -> Unit,
    onAddToPlaylist: (RadioStation) -> Unit
) {
    when (selectedTab) {
        AireamTab.STATIONS -> StationsScreen(
            stations = uiState.filteredStations,
            totalCount = uiState.allStations.size,
            searchQuery = uiState.searchQuery,
            isLoading = uiState.isLoading,
            favoriteUrls = uiState.preferences.favoriteUrls,
            activeStationUrl = uiState.playback.station?.streamUrl,
            playbackStatus = uiState.playback.status,
            isOledMode = isOled,
            bottomPadding = bottomPadding,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onStationSelect = { station ->
                onBeforePlay()
                viewModel.playStation(station, QueueSource.ALL)
            },
            onToggleFavorite = viewModel::toggleFavorite,
            onAddToPlaylist = onAddToPlaylist
        )

        AireamTab.FAVORITES -> FavoritesScreen(
            allStations = uiState.allStations,
            favoriteStations = uiState.favoriteStations,
            favoriteUrls = uiState.preferences.favoriteUrls,
            playlists = uiState.preferences.playlists,
            activeStationUrl = uiState.playback.station?.streamUrl,
            playbackStatus = uiState.playback.status,
            isOledMode = isOled,
            bottomPadding = bottomPadding,
            onStationSelect = { station ->
                onBeforePlay()
                viewModel.playStation(station, QueueSource.FAVORITES)
            },
            onPlaylistStationSelect = { station, playlist ->
                onBeforePlay()
                viewModel.playFromPlaylist(station, playlist)
            },
            onToggleFavorite = viewModel::toggleFavorite,
            onAddToPlaylist = onAddToPlaylist,
            onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
            onRenamePlaylist = viewModel::renamePlaylist,
            onDeletePlaylist = viewModel::deletePlaylist,
            onSetPlaylistStations = viewModel::setPlaylistStations
        )

        AireamTab.SETTINGS -> SettingsScreen(
            themeMode = uiState.preferences.themeMode,
            accentColor = uiState.preferences.accentColor,
            bottomPadding = bottomPadding,
            onThemeModeChange = viewModel::setThemeMode,
            onAccentColorChange = viewModel::setAccentColor
        )
    }
}
