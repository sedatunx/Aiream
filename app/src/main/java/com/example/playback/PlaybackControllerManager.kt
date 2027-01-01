package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.data.RadioStation
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}

data class PlaybackSnapshot(
    val station: RadioStation? = null,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val icyTitle: String? = null,
    val streamQuality: String? = null,
    val errorText: String? = null,
    val queueSource: QueueSource = QueueSource.ALL,
    val queueLabel: String? = null,
    val queueIndex: Int = -1,
    val queueSize: Int = 0,
    val sleepTimerEndMs: Long = 0L
)

class PlaybackControllerManager(private val context: Context) {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private val listener = object : MediaController.Listener, Player.Listener {
        override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
            applyExtras(extras, controller)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            controller?.let { applyExtras(it.sessionExtras, it) }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            controller?.let { applyExtras(it.sessionExtras, it) }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, RadioPlaybackService::class.java))
        val future = MediaController.Builder(context, token)
            .setListener(listener)
            .buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val mc = future.get()
                    controller = mc
                    mc.addListener(listener)
                    applyExtras(mc.sessionExtras, mc)
                    mc.sendCustomCommand(
                        SessionCommand(RadioPlaybackService.CMD_SYNC_STATE, Bundle.EMPTY),
                        Bundle.EMPTY
                    )
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun seedLastStationIfIdle(station: RadioStation) {
        _state.update { current ->
            if (current.station == null) {
                current.copy(station = station, status = PlaybackStatus.IDLE)
            } else current
        }
    }

    fun playFromQueue(
        station: RadioStation,
        queue: List<RadioStation>,
        source: QueueSource,
        queueLabel: String? = null
    ) {
        val index = queue.indexOfFirst { it.streamUrl == station.streamUrl }.coerceAtLeast(0)
        val effectiveQueue = if (queue.isNotEmpty()) queue else listOf(station)

        // Optimistic immediate UI update for crisp feedback
        _state.update {
            it.copy(
                station = station,
                status = PlaybackStatus.BUFFERING,
                icyTitle = null,
                streamQuality = null,
                errorText = null,
                queueSource = source,
                queueLabel = queueLabel,
                queueIndex = index,
                queueSize = effectiveQueue.size
            )
        }

        val args = Bundle().apply {
            putStringArrayList(
                RadioPlaybackService.EXTRA_QUEUE_NAMES,
                ArrayList(effectiveQueue.map { it.name })
            )
            putStringArrayList(
                RadioPlaybackService.EXTRA_QUEUE_URLS,
                ArrayList(effectiveQueue.map { it.streamUrl })
            )
            putInt(RadioPlaybackService.EXTRA_STATION_INDEX, index)
            putString(RadioPlaybackService.EXTRA_QUEUE_SOURCE, source.key)
            putString(RadioPlaybackService.EXTRA_QUEUE_LABEL, queueLabel)
        }
        sendCommand(RadioPlaybackService.CMD_PLAY_STATION, args)
    }

    fun togglePlayPause(fallbackQueue: List<RadioStation>, fallbackSource: QueueSource) {
        val current = _state.value
        val mc = controller
        when (current.status) {
            PlaybackStatus.PLAYING, PlaybackStatus.BUFFERING -> {
                mc?.pause()
                _state.update { it.copy(status = PlaybackStatus.PAUSED, errorText = null) }
            }
            PlaybackStatus.PAUSED, PlaybackStatus.ERROR, PlaybackStatus.IDLE -> {
                val st = current.station ?: fallbackQueue.firstOrNull() ?: return
                if (current.queueSize == 0 || current.station == null || mc == null ||
                    mc.sessionExtras.getString(RadioPlaybackService.EXTRA_CURRENT_URL) == null
                ) {
                    playFromQueue(st, fallbackQueue.ifEmpty { listOf(st) }, fallbackSource)
                } else {
                    _state.update { it.copy(status = PlaybackStatus.BUFFERING, errorText = null) }
                    sendCommand(RadioPlaybackService.CMD_RESUME_LIVE, Bundle.EMPTY)
                }
            }
        }
    }

    fun skipNext() {
        if (_state.value.queueSize <= 1) return
        _state.update {
            it.copy(
                status = PlaybackStatus.BUFFERING,
                icyTitle = null,
                streamQuality = null,
                errorText = null
            )
        }
        sendCommand(RadioPlaybackService.CMD_SKIP_NEXT, Bundle.EMPTY)
    }

    fun skipPrevious() {
        if (_state.value.queueSize <= 1) return
        _state.update {
            it.copy(
                status = PlaybackStatus.BUFFERING,
                icyTitle = null,
                streamQuality = null,
                errorText = null
            )
        }
        sendCommand(RadioPlaybackService.CMD_SKIP_PREVIOUS, Bundle.EMPTY)
    }

    fun setSleepTimer(minutes: Int) {
        val args = Bundle().apply {
            putInt(RadioPlaybackService.EXTRA_SLEEP_MINUTES, minutes)
        }
        sendCommand(RadioPlaybackService.CMD_SET_SLEEP_TIMER, args)
    }

    private fun sendCommand(action: String, args: Bundle) {
        val mc = controller
        if (mc != null) {
            mc.sendCustomCommand(SessionCommand(action, Bundle.EMPTY), args)
        } else {
            connect()
            controllerFuture?.addListener(
                {
                    runCatching {
                        controller?.sendCustomCommand(SessionCommand(action, Bundle.EMPTY), args)
                    }
                },
                ContextCompat.getMainExecutor(context)
            )
        }
    }

    private fun applyExtras(extras: Bundle, mc: MediaController) {
        val url = extras.getString(RadioPlaybackService.EXTRA_CURRENT_URL)
        val name = extras.getString(RadioPlaybackService.EXTRA_CURRENT_NAME)
        if (url == null || name == null) return

        val errorText = extras.getString(RadioPlaybackService.EXTRA_ERROR_TEXT)
        val userPaused = extras.getBoolean(RadioPlaybackService.EXTRA_USER_PAUSED, true)
        val isBuffering = extras.getBoolean(RadioPlaybackService.EXTRA_IS_BUFFERING, false)
        val isPlaying = extras.getBoolean(RadioPlaybackService.EXTRA_IS_PLAYING, false)

        val status = when {
            !errorText.isNullOrBlank() -> PlaybackStatus.ERROR
            isPlaying && !userPaused -> PlaybackStatus.PLAYING
            isBuffering && !userPaused -> PlaybackStatus.BUFFERING
            userPaused -> PlaybackStatus.PAUSED
            else -> PlaybackStatus.IDLE
        }

        _state.update {
            it.copy(
                station = RadioStation(name = name, streamUrl = url),
                status = status,
                icyTitle = extras.getString(RadioPlaybackService.EXTRA_ICY_TITLE),
                streamQuality = extras.getString(RadioPlaybackService.EXTRA_STREAM_QUALITY),
                errorText = errorText,
                queueSource = QueueSource.fromKey(extras.getString(RadioPlaybackService.EXTRA_QUEUE_SOURCE)),
                queueLabel = extras.getString(RadioPlaybackService.EXTRA_QUEUE_LABEL),
                queueIndex = extras.getInt(RadioPlaybackService.EXTRA_STATION_INDEX, -1),
                queueSize = extras.getInt(RadioPlaybackService.EXTRA_QUEUE_SIZE, 0),
                sleepTimerEndMs = extras.getLong(RadioPlaybackService.EXTRA_SLEEP_END_MS, 0L)
            )
        }
    }

    fun release() {
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
