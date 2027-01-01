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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.playback.QueueSource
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

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    NavigationRail(
                        containerColor = if (isOled) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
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

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val contentBottom = PaddingValues(bottom = if (hasMiniPlayer) 84.dp else 0.dp)
                        TabContent(
                            selectedTab = selectedTab,
                            uiState = uiState,
                            isOled = isOled,
                            bottomPadding = contentBottom,
                            viewModel = viewModel,
                            onBeforePlay = ensureNotificationPermission
                        )

                        if (hasMiniPlayer) {
                            MiniPlayerBar(
                                playback = uiState.playback,
                                isOledMode = isOled,
                                onOpenFullPlayer = { isFullPlayerOpen = true },
                                onTogglePlayPause = {
                                    ensureNotificationPermission()
                                    viewModel.togglePlayPause()
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = if (isOled) Color.Black else MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        Column(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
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
                                containerColor = if (isOled) {
                                    Color.Black
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                tonalElevation = if (isOled) 0.dp else 2.dp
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
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        TabContent(
                            selectedTab = selectedTab,
                            uiState = uiState,
                            isOled = isOled,
                            bottomPadding = innerPadding,
                            viewModel = viewModel,
                            onBeforePlay = ensureNotificationPermission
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
    }
}

@Composable
private fun TabContent(
    selectedTab: AireamTab,
    uiState: AireamUiState,
    isOled: Boolean,
    bottomPadding: PaddingValues,
    viewModel: AireamViewModel,
    onBeforePlay: () -> Unit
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
            onToggleFavorite = viewModel::toggleFavorite
        )

        AireamTab.FAVORITES -> FavoritesScreen(
            favoriteStations = uiState.favoriteStations,
            activeStationUrl = uiState.playback.station?.streamUrl,
            playbackStatus = uiState.playback.status,
            isOledMode = isOled,
            bottomPadding = bottomPadding,
            onStationSelect = { station ->
                onBeforePlay()
                viewModel.playStation(station, QueueSource.FAVORITES)
            },
            onToggleFavorite = viewModel::toggleFavorite
        )

        AireamTab.SETTINGS -> SettingsScreen(
            themeMode = uiState.preferences.themeMode,
            accentColor = uiState.preferences.accentColor,
            totalStationsCount = uiState.allStations.size,
            bottomPadding = bottomPadding,
            onThemeModeChange = viewModel::setThemeMode,
            onAccentColorChange = viewModel::setAccentColor
        )
    }
}
