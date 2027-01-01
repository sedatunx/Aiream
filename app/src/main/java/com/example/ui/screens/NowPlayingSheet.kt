package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.artwork.CoverArtGenerator
import com.example.artwork.StationCoverArt
import com.example.ui.components.AmbientPlayerBackdrop
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaybackStatus
import com.example.playback.QueueSource
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun NowPlayingSheet(
    playback: PlaybackSnapshot,
    isFavorite: Boolean,
    isOledMode: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetSleepTimer: (Int) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val station = playback.station ?: return
    val coverSpec = remember(station.streamUrl) { CoverArtGenerator.specFor(station.streamUrl) }
    var showSleepDialog by remember { mutableStateOf(false) }

    // Live countdown tick when sleep timer is active
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(playback.sleepTimerEndMs) {
        while (playback.sleepTimerEndMs > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
        nowMs = System.currentTimeMillis()
    }
    val remainingMs = (playback.sleepTimerEndMs - nowMs).coerceAtLeast(0L)
    val isTimerActive = remainingMs > 0L

    val isPlaying = playback.status == PlaybackStatus.PLAYING
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.91f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "cover_scale"
    )
    val artCorner by animateDpAsState(
        targetValue = if (isPlaying) 36.dp else 26.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "cover_corner"
    )
    val playCorner by animateDpAsState(
        targetValue = if (isPlaying) 26.dp else 44.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "play_shape"
    )

    val baseBgColor = if (isOledMode) Color.Black else MaterialTheme.colorScheme.background

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(baseBgColor)
            .testTag("now_playing_screen"),
        color = Color.Transparent
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientPlayerBackdrop(
                coverSpec = coverSpec,
                baseColor = baseBgColor,
                isOledMode = isOledMode,
                modifier = Modifier.fillMaxSize()
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
            val minContentHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minContentHeight)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("now_playing_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.close_player),
                            modifier = Modifier.size(30.dp),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    val queueLabel = when (playback.queueSource) {
                        QueueSource.FAVORITES -> stringResource(R.string.queue_favorites)
                        QueueSource.SEARCH -> stringResource(R.string.queue_search)
                        QueueSource.PLAYLIST -> playback.queueLabel?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.queue_playlist)
                        QueueSource.ALL -> stringResource(R.string.queue_all)
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                            border = if (isOledMode) BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline) else null
                        ) {
                            Text(
                                text = queueLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isTimerActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showSleepDialog = true }
                                    .padding(horizontal = 8.dp)
                                    .testTag("now_playing_sleep_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = stringResource(R.string.sleep_timer),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = formatRemaining(remainingMs),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { showSleepDialog = true },
                                modifier = Modifier.testTag("now_playing_sleep_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = stringResource(R.string.sleep_timer),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("now_playing_favorite")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (isFavorite) R.string.remove_favorite else R.string.add_favorite
                                ),
                                tint = if (isFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                },
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Unified centered player cluster: Cover + Info + Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Large expressive cover art
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                scaleX = artScale
                                scaleY = artScale
                            }
                            .shadow(
                                elevation = if (isOledMode) 0.dp else 18.dp,
                                shape = RoundedCornerShape(artCorner),
                                ambientColor = coverSpec.accentA,
                                spotColor = coverSpec.accentB
                            )
                            .clip(RoundedCornerShape(artCorner))
                    ) {
                    StationCoverArt(
                        stationName = station.name,
                        streamUrl = station.streamUrl
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Station name
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // ICY song metadata / live status badge
                val subtitleText = when (playback.status) {
                    PlaybackStatus.BUFFERING -> stringResource(R.string.status_buffering)
                    PlaybackStatus.ERROR -> playback.errorText ?: stringResource(R.string.status_error)
                    PlaybackStatus.PAUSED -> stringResource(R.string.status_paused)
                    PlaybackStatus.IDLE -> stringResource(R.string.status_idle)
                    PlaybackStatus.PLAYING -> playback.icyTitle?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.status_playing)
                }

                val isError = playback.status == PlaybackStatus.ERROR
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        isError -> MaterialTheme.colorScheme.errorContainer
                        isPlaying -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                    },
                    modifier = if (isError) {
                        Modifier.clickable(onClick = onTogglePlayPause)
                    } else {
                        Modifier
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (playback.status) {
                            PlaybackStatus.PLAYING -> Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            PlaybackStatus.ERROR -> Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            PlaybackStatus.BUFFERING -> CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            else -> Unit
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = if (isError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (isError) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.retry),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                val qualityText = playback.streamQuality?.takeIf {
                    it.isNotBlank() && playback.status == PlaybackStatus.PLAYING
                }
                if (qualityText != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = qualityText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = androidx.compose.ui.unit.TextUnit(
                                0.4f,
                                androidx.compose.ui.unit.TextUnitType.Sp
                            )
                        ),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("now_playing_stream_quality")
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                } else {
                    Spacer(modifier = Modifier.height(36.dp))
                }

                // Expressive transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = onPrevious,
                        enabled = playback.queueSize > 1,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("now_playing_prev")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.previous_station),
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        shape = RoundedCornerShape(playCorner),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .size(88.dp)
                            .testTag("now_playing_play_pause")
                    ) {
                        val showPause = playback.status == PlaybackStatus.PLAYING ||
                            playback.status == PlaybackStatus.BUFFERING
                        AnimatedContent(
                            targetState = showPause,
                            transitionSpec = {
                                fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                                    fadeOut(spring(stiffness = Spring.StiffnessMedium))
                            },
                            label = "now_playing_transport"
                        ) { active ->
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = stringResource(R.string.pause),
                                    modifier = Modifier.size(44.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.play),
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    FilledTonalIconButton(
                        onClick = onNext,
                        enabled = playback.queueSize > 1,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("now_playing_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.next_station),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
            }
        }
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            isTimerActive = isTimerActive,
            remainingFormatted = if (isTimerActive) formatRemaining(remainingMs) else null,
            onSelectMinutes = { mins ->
                onSetSleepTimer(mins)
                showSleepDialog = false
            },
            onDismiss = { showSleepDialog = false }
        )
    }
}

@Composable
private fun SleepTimerDialog(
    isTimerActive: Boolean,
    remainingFormatted: String?,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(15, 30, 60, 90)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = null
            )
        },
        title = {
            Text(text = stringResource(R.string.sleep_timer))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (remainingFormatted != null) {
                    Text(
                        text = "Kalan süre: $remainingFormatted",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                options.forEach { mins ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectMinutes(mins) }
                            .testTag("sleep_option_$mins")
                    ) {
                        Text(
                            text = "$mins dakika",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isTimerActive) {
                TextButton(
                    onClick = { onSelectMinutes(0) },
                    modifier = Modifier.testTag("sleep_option_cancel")
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_cancel),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Kapat")
            }
        }
    )
}

private fun formatRemaining(remainingMs: Long): String {
    val totalSeconds = (remainingMs / 1_000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
}
