package com.example.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.metadata.icy.IcyHeaders
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.artwork.CoverArtGenerator
import com.example.data.PreferencesRepository
import com.example.data.RadioStation
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

enum class QueueSource(val key: String) {
    ALL("all"),
    SEARCH("search"),
    FAVORITES("favorites"),
    PLAYLIST("playlist");

    companion object {
        fun fromKey(key: String?): QueueSource =
            entries.firstOrNull { it.key == key } ?: ALL
    }
}

@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var okHttpClient: OkHttpClient
    private lateinit var exoPlayer: ExoPlayer
    private lateinit var mediaSession: MediaSession
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var connectivityManager: ConnectivityManager

    private var queue: List<RadioStation> = emptyList()
    private var currentIndex: Int = -1
    private var queueSource: QueueSource = QueueSource.ALL
    private var queueLabel: String? = null

    private var currentStation: RadioStation? = null
    private var resolvedStreamUrl: String? = null
    private var currentIcyTitle: String? = null
    private var currentStreamQuality: String? = null
    private var icyBitrateBps: Int = Format.NO_VALUE
    private var playbackErrorText: String? = null

    private var userPaused: Boolean = true
    private var isSwitchingStation: Boolean = false
    private var retryCount: Int = 0
    private var switchGeneration: Long = 0L
    private var retryJob: Job? = null
    private var prepareJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var sleepTimerEndMs: Long = 0L

    private var isNetworkAvailable: Boolean = true
    private var networkCallbackRegistered: Boolean = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            serviceScope.launch {
                val wasOffline = !isNetworkAvailable
                isNetworkAvailable = true
                if (wasOffline && !userPaused && currentStation != null) {
                    val state = exoPlayer.playbackState
                    if (playbackErrorText != null || state == Player.STATE_IDLE || state == Player.STATE_ENDED) {
                        retryCount = 0
                        playbackErrorText = null
                        startStation(currentStation!!, isRetry = false)
                    }
                }
            }
        }

        override fun onLost(network: Network) {
            serviceScope.launch {
                isNetworkAvailable = hasActiveInternet()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(applicationContext)
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        isNetworkAvailable = hasActiveInternet()

        createNotificationChannel()
        val baseNotificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setNotificationId(NOTIFICATION_ID)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_notification_radio)
            }
        setMediaNotificationProvider(object : MediaNotification.Provider {
            override fun createNotification(
                mediaSession: MediaSession,
                customLayout: ImmutableList<CommandButton>,
                actionFactory: MediaNotification.ActionFactory,
                onNotificationChangedCallback: MediaNotification.Provider.Callback
            ): MediaNotification {
                val base = baseNotificationProvider.createNotification(
                    mediaSession,
                    customLayout,
                    actionFactory,
                    onNotificationChangedCallback
                )
                val stationUrl = currentStation?.streamUrl ?: return base
                val cover = runCatching {
                    CoverArtGenerator.getOrCreateBitmap(
                        streamUrl = stationUrl,
                        sizePx = 256
                    )
                }.getOrNull() ?: return base
                val updated = runCatching {
                    android.app.Notification.Builder
                        .recoverBuilder(this@RadioPlaybackService, base.notification)
                        .setLargeIcon(cover)
                        .build()
                }.getOrDefault(base.notification)
                return MediaNotification(base.notificationId, updated)
            }

            override fun handleCustomCommand(
                session: MediaSession,
                action: String,
                extras: Bundle
            ): Boolean = baseNotificationProvider.handleCustomCommand(session, action, extras)
        })

        okHttpClient = OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        val okHttpDataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent("Aiream/1.0 (Android Radio)")
            .setDefaultRequestProperties(mapOf("Icy-MetaData" to "1"))

        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(okHttpDataSourceFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        exoPlayer.addListener(playerListener)

        // Wrap ExoPlayer so Next/Previous/Play on notification, lock screen & Bluetooth headsets
        // always control our active station queue and restart live streams from live edge!
        val forwardingPlayer = object : ForwardingPlayer(exoPlayer) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .add(Player.COMMAND_PLAY_PAUSE)
                    .build()
            }

            override fun hasNextMediaItem(): Boolean = queue.size > 1

            override fun hasPreviousMediaItem(): Boolean = queue.size > 1

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> queue.size > 1
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun play() {
                resumeLiveOrStart()
            }

            override fun pause() {
                pausePlaybackByUser()
            }

            override fun seekToNext() {
                playNextStation()
            }

            override fun seekToNextMediaItem() {
                playNextStation()
            }

            override fun seekToPrevious() {
                playPreviousStation()
            }

            override fun seekToPreviousMediaItem() {
                playPreviousStation()
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, forwardingPlayer)
            .setSessionActivity(sessionPendingIntent)
            .setCallback(sessionCallback)
            .build()

        registerNetworkCallbackSafe()
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                retryCount = 0
                playbackErrorText = null
                updateStreamQuality()
            } else if (playbackState == Player.STATE_ENDED &&
                !userPaused &&
                !isSwitchingStation &&
                resolvedStreamUrl != null &&
                exoPlayer.mediaItemCount > 0
            ) {
                scheduleRetryOrFail()
            }
            broadcastCustomState()
        }

        override fun onTracksChanged(tracks: Tracks) {
            if (exoPlayer.mediaItemCount == 0 || resolvedStreamUrl == null) return
            if (updateStreamQuality()) {
                broadcastCustomState()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) updateStreamQuality()
            broadcastCustomState()
        }

        override fun onPlayerError(error: PlaybackException) {
            if (userPaused || isSwitchingStation || resolvedStreamUrl == null || exoPlayer.mediaItemCount == 0) return
            scheduleRetryOrFail()
        }

        override fun onMetadata(metadata: androidx.media3.common.Metadata) {
            if (exoPlayer.mediaItemCount == 0 || resolvedStreamUrl == null) return
            val station = currentStation ?: return
            if (exoPlayer.currentMediaItem?.mediaId != station.streamUrl) return
            var changed = false
            for (i in 0 until metadata.length()) {
                val entry = metadata.get(i)
                when (entry) {
                    is IcyInfo -> {
                        val title = entry.title?.trim()
                        if (!title.isNullOrEmpty() && title != currentIcyTitle) {
                            currentIcyTitle = title
                            refreshSessionMetadata(station, title)
                            changed = true
                        }
                    }
                    is IcyHeaders -> {
                        if (entry.bitrate > 0 && entry.bitrate != icyBitrateBps) {
                            icyBitrateBps = entry.bitrate
                            if (updateStreamQuality()) changed = true
                        }
                    }
                }
            }
            if (changed) broadcastCustomState()
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            if (exoPlayer.mediaItemCount == 0 || resolvedStreamUrl == null) return
            val station = currentStation ?: return
            if (exoPlayer.currentMediaItem?.mediaId != station.streamUrl) return
            val candidate = mediaMetadata.title?.toString()?.trim()
            if (!candidate.isNullOrEmpty() &&
                candidate != station.name &&
                candidate != currentIcyTitle
            ) {
                currentIcyTitle = candidate
                refreshSessionMetadata(station, candidate)
                broadcastCustomState()
            }
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(SessionCommand(CMD_PLAY_STATION, Bundle.EMPTY))
                .add(SessionCommand(CMD_SET_SLEEP_TIMER, Bundle.EMPTY))
                .add(SessionCommand(CMD_RESUME_LIVE, Bundle.EMPTY))
                .add(SessionCommand(CMD_SYNC_STATE, Bundle.EMPTY))
                .add(SessionCommand(CMD_SET_QUEUE_ONLY, Bundle.EMPTY))
                .add(SessionCommand(CMD_SKIP_NEXT, Bundle.EMPTY))
                .add(SessionCommand(CMD_SKIP_PREVIOUS, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onPostConnect(session: MediaSession, controller: MediaSession.ControllerInfo) {
            super.onPostConnect(session, controller)
            broadcastCustomState()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                CMD_PLAY_STATION -> {
                    val names = args.getStringArrayList(EXTRA_QUEUE_NAMES) ?: arrayListOf()
                    val urls = args.getStringArrayList(EXTRA_QUEUE_URLS) ?: arrayListOf()
                    val index = args.getInt(EXTRA_STATION_INDEX, 0)
                    val source = QueueSource.fromKey(args.getString(EXTRA_QUEUE_SOURCE))
                    val label = args.getString(EXTRA_QUEUE_LABEL)
                    if (names.size == urls.size && names.isNotEmpty()) {
                        queue = names.indices.map { i ->
                            RadioStation(name = names[i], streamUrl = urls[i])
                        }
                        queueSource = source
                        queueLabel = label
                        currentIndex = index.coerceIn(0, queue.lastIndex)
                        startStation(queue[currentIndex], isRetry = false)
                    }
                }

                CMD_SET_QUEUE_ONLY -> {
                    val names = args.getStringArrayList(EXTRA_QUEUE_NAMES) ?: arrayListOf()
                    val urls = args.getStringArrayList(EXTRA_QUEUE_URLS) ?: arrayListOf()
                    val source = QueueSource.fromKey(args.getString(EXTRA_QUEUE_SOURCE))
                    val label = args.getString(EXTRA_QUEUE_LABEL)
                    val targetUrl = args.getString(EXTRA_TARGET_URL)
                    if (names.size == urls.size && names.isNotEmpty()) {
                        queue = names.indices.map { i ->
                            RadioStation(name = names[i], streamUrl = urls[i])
                        }
                        queueSource = source
                        queueLabel = label
                        if (targetUrl != null) {
                            val foundIdx = queue.indexOfFirst { it.streamUrl == targetUrl }
                            if (foundIdx >= 0) currentIndex = foundIdx
                        }
                        broadcastCustomState()
                    }
                }

                CMD_SET_SLEEP_TIMER -> {
                    val minutes = args.getInt(EXTRA_SLEEP_MINUTES, 0)
                    setSleepTimer(minutes)
                }

                CMD_RESUME_LIVE -> {
                    resumeLiveOrStart()
                }

                CMD_SKIP_NEXT -> {
                    playNextStation()
                }

                CMD_SKIP_PREVIOUS -> {
                    playPreviousStation()
                }

                CMD_SYNC_STATE -> {
                    broadcastCustomState()
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    private fun startStation(station: RadioStation, isRetry: Boolean) {
        prepareJob?.cancel()
        retryJob?.cancel()
        val generation = ++switchGeneration

        currentStation = station
        resolvedStreamUrl = null
        userPaused = false
        playbackErrorText = null

        if (!isRetry) {
            retryCount = 0
            currentIcyTitle = null
            serviceScope.launch {
                preferencesRepository.saveLastStation(station.streamUrl, station.name)
            }
        }
        currentStreamQuality = null
        icyBitrateBps = Format.NO_VALUE

        val cleanUrl = PlaylistResolver.sanitizeStreamUrl(station.streamUrl)
        isSwitchingStation = true

        if (!PlaylistResolver.isPlaylistFile(cleanUrl)) {
            // Direct stream (MP3/AAC/HLS): switch atomically in one frame without clearing
            // media items or toggling playWhenReady=false so the notification never closes/reopens.
            resolvedStreamUrl = cleanUrl
            isSwitchingStation = false
            runCatching {
                val item = buildMediaItem(station, cleanUrl, currentIcyTitle)
                exoPlayer.setMediaItem(item, /* resetPosition= */ true)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
            }.onFailure {
                if (generation == switchGeneration && !userPaused) {
                    scheduleRetryOrFail()
                }
            }
            broadcastCustomState(forceBuffering = true)
            return
        }

        // Playlist file (.pls/.m3u): stop old audio and swap in a metadata-only item immediately
        // while keeping playWhenReady=true and the notification pinned in foreground.
        exoPlayer.stop()
        runCatching {
            val placeholder = buildMetadataOnlyItem(station)
            exoPlayer.setMediaItem(placeholder, /* resetPosition= */ true)
            exoPlayer.playWhenReady = true
        }
        broadcastCustomState(forceBuffering = true)

        prepareJob = serviceScope.launch {
            val streamUrl = PlaylistResolver.resolve(cleanUrl, okHttpClient)
            if (generation != switchGeneration || userPaused) return@launch
            resolvedStreamUrl = streamUrl
            isSwitchingStation = false

            runCatching {
                val item = buildMediaItem(station, streamUrl, currentIcyTitle)
                exoPlayer.setMediaItem(item, /* resetPosition= */ true)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
            }.onFailure {
                if (generation == switchGeneration && !userPaused) {
                    scheduleRetryOrFail()
                }
                return@launch
            }
            broadcastCustomState(forceBuffering = true)
        }
    }

    private fun pausePlaybackByUser() {
        switchGeneration += 1
        isSwitchingStation = false
        userPaused = true
        retryJob?.cancel()
        prepareJob?.cancel()
        exoPlayer.playWhenReady = false
        exoPlayer.stop() // Release stale buffer so next play starts at live edge!
        playbackErrorText = null
        broadcastCustomState()
    }

    private fun resumeLiveOrStart() {
        val station = currentStation ?: return
        userPaused = false
        retryCount = 0
        playbackErrorText = null
        startStation(station, isRetry = false)
    }

    private fun playNextStation() {
        if (queue.isEmpty()) return
        currentIndex = if (currentIndex + 1 in queue.indices) currentIndex + 1 else 0
        startStation(queue[currentIndex], isRetry = false)
    }

    private fun playPreviousStation() {
        if (queue.isEmpty()) return
        currentIndex = if (currentIndex - 1 in queue.indices) currentIndex - 1 else queue.lastIndex
        startStation(queue[currentIndex], isRetry = false)
    }

    private fun scheduleRetryOrFail() {
        val station = currentStation ?: return
        val generation = switchGeneration
        retryJob?.cancel()
        if (retryCount < MAX_RETRIES) {
            retryCount += 1
            retryJob = serviceScope.launch {
                delay(RETRY_DELAY_MS)
                if (generation == switchGeneration && !userPaused && currentStation?.streamUrl == station.streamUrl) {
                    startStation(station, isRetry = true)
                }
            }
            broadcastCustomState(forceBuffering = true)
        } else {
            playbackErrorText = getString(R.string.status_error)
            exoPlayer.playWhenReady = false
            exoPlayer.stop()
            broadcastCustomState()
        }
    }

    private fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            sleepTimerEndMs = 0L
            broadcastCustomState()
            return
        }
        val durationMs = minutes * 60_000L
        sleepTimerEndMs = System.currentTimeMillis() + durationMs
        sleepTimerJob = serviceScope.launch {
            delay(durationMs)
            sleepTimerEndMs = 0L
            pausePlaybackByUser()
            broadcastCustomState()
        }
        broadcastCustomState()
    }

    private fun buildMetadataOnlyItem(station: RadioStation): MediaItem {
        val subtitle = getString(R.string.status_buffering)
        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setArtist(subtitle)
            .setDisplayTitle(station.name)
            .setSubtitle(subtitle)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()
        return MediaItem.Builder()
            .setMediaId(station.streamUrl)
            .setUri(Uri.EMPTY)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun buildMediaItem(station: RadioStation, playableUrl: String, icyTitle: String?): MediaItem {
        val displaySubtitle = if (!icyTitle.isNullOrBlank()) icyTitle else getString(R.string.app_name)
        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setArtist(displaySubtitle)
            .setDisplayTitle(station.name)
            .setSubtitle(displaySubtitle)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()

        val builder = MediaItem.Builder()
            .setMediaId(station.streamUrl)
            .setUri(Uri.parse(playableUrl))
            .setMediaMetadata(metadata)

        if (PlaylistResolver.isHlsUrl(playableUrl)) {
            builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

        return builder.build()
    }

    private fun refreshSessionMetadata(station: RadioStation, icyTitle: String?) {
        if (currentStation?.streamUrl != station.streamUrl) return
        val playableUrl = resolvedStreamUrl ?: return
        if (exoPlayer.mediaItemCount > 0 && exoPlayer.currentMediaItem?.mediaId == station.streamUrl) {
            runCatching {
                val updated = buildMediaItem(station, playableUrl, icyTitle)
                exoPlayer.replaceMediaItem(0, updated)
            }
        }
    }

    private fun updateStreamQuality(): Boolean {
        val format = exoPlayer.audioFormat
        val codecLabel = when {
            format == null -> null
            format.codecs?.contains("mp4a.40.5", ignoreCase = true) == true ||
                format.codecs?.contains("mp4a.40.29", ignoreCase = true) == true -> "HE-AAC"
            format.sampleMimeType == MimeTypes.AUDIO_AAC -> "AAC"
            format.sampleMimeType == MimeTypes.AUDIO_MPEG -> "MP3"
            format.sampleMimeType == MimeTypes.AUDIO_OPUS -> "Opus"
            format.sampleMimeType == MimeTypes.AUDIO_FLAC -> "FLAC"
            format.sampleMimeType == MimeTypes.AUDIO_VORBIS -> "OGG"
            format.sampleMimeType == MimeTypes.AUDIO_AC3 -> "AC3"
            format.sampleMimeType == MimeTypes.AUDIO_E_AC3 -> "E-AC3"
            else -> null
        }

        val rawBitrate = when {
            format != null && format.bitrate > 0 -> format.bitrate
            format != null && format.averageBitrate > 0 -> format.averageBitrate
            format != null && format.peakBitrate > 0 -> format.peakBitrate
            icyBitrateBps > 0 -> icyBitrateBps
            else -> Format.NO_VALUE
        }
        val bitrateLabel = if (rawBitrate > 0) {
            val kbps = (rawBitrate + 500) / 1000
            if (kbps in 8..2000) "$kbps kbps" else null
        } else {
            null
        }

        val sampleRateLabel = if (format != null && format.sampleRate > 0) {
            val sr = format.sampleRate
            if (sr % 1000 == 0) {
                "${sr / 1000} kHz"
            } else {
                String.format(java.util.Locale.US, "%.1f kHz", sr / 1000.0)
            }
        } else {
            null
        }

        val parts = listOfNotNull(codecLabel, bitrateLabel, sampleRateLabel)
        val newLabel = parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
        val changed = newLabel != currentStreamQuality
        currentStreamQuality = newLabel
        return changed
    }

    private fun broadcastCustomState(forceBuffering: Boolean = false) {
        if (!::mediaSession.isInitialized) return
        val station = currentStation
        val isBuffering = forceBuffering || exoPlayer.playbackState == Player.STATE_BUFFERING
        val isPlaying = exoPlayer.isPlaying
        val extras = Bundle().apply {
            putString(EXTRA_CURRENT_URL, station?.streamUrl)
            putString(EXTRA_CURRENT_NAME, station?.name)
            putString(EXTRA_ICY_TITLE, currentIcyTitle)
            putString(EXTRA_STREAM_QUALITY, currentStreamQuality)
            putString(EXTRA_ERROR_TEXT, playbackErrorText)
            putString(EXTRA_QUEUE_SOURCE, queueSource.key)
            putString(EXTRA_QUEUE_LABEL, queueLabel)
            putInt(EXTRA_STATION_INDEX, currentIndex)
            putInt(EXTRA_QUEUE_SIZE, queue.size)
            putBoolean(EXTRA_USER_PAUSED, userPaused)
            putBoolean(EXTRA_IS_BUFFERING, isBuffering && playbackErrorText == null && !userPaused)
            putBoolean(EXTRA_IS_PLAYING, isPlaying)
            putLong(EXTRA_SLEEP_END_MS, sleepTimerEndMs)
        }
        mediaSession.setSessionExtras(extras)
    }

    private fun hasActiveInternet(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkCallbackSafe() {
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(req, networkCallback)
            networkCallbackRegistered = true
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return if (::mediaSession.isInitialized) mediaSession else null
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        super.onUpdateNotification(session, startInForegroundRequired || isSwitchingStation)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession.player
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        if (networkCallbackRegistered) {
            runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        }
        retryJob?.cancel()
        prepareJob?.cancel()
        sleepTimerJob?.cancel()
        serviceScope.cancel()
        if (::mediaSession.isInitialized) {
            mediaSession.player
            exoPlayer.removeListener(playerListener)
            exoPlayer.release()
            mediaSession.release()
        }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "aiream_radio_playback"
        const val NOTIFICATION_ID = 1001
        private const val MAX_RETRIES = 2
        private const val RETRY_DELAY_MS = 1_200L

        const val CMD_PLAY_STATION = "com.sedatunx.aiream.PLAY_STATION"
        const val CMD_SET_SLEEP_TIMER = "com.sedatunx.aiream.SET_SLEEP_TIMER"
        const val CMD_RESUME_LIVE = "com.sedatunx.aiream.RESUME_LIVE"
        const val CMD_SYNC_STATE = "com.sedatunx.aiream.SYNC_STATE"
        const val CMD_SET_QUEUE_ONLY = "com.sedatunx.aiream.SET_QUEUE_ONLY"
        const val CMD_SKIP_NEXT = "com.sedatunx.aiream.SKIP_NEXT"
        const val CMD_SKIP_PREVIOUS = "com.sedatunx.aiream.SKIP_PREVIOUS"

        const val EXTRA_QUEUE_NAMES = "queue_names"
        const val EXTRA_QUEUE_URLS = "queue_urls"
        const val EXTRA_STATION_INDEX = "station_index"
        const val EXTRA_QUEUE_SIZE = "queue_size"
        const val EXTRA_QUEUE_SOURCE = "queue_source"
        const val EXTRA_QUEUE_LABEL = "queue_label"
        const val EXTRA_TARGET_URL = "target_url"
        const val EXTRA_SLEEP_MINUTES = "sleep_minutes"

        const val EXTRA_CURRENT_URL = "current_url"
        const val EXTRA_CURRENT_NAME = "current_name"
        const val EXTRA_ICY_TITLE = "icy_title"
        const val EXTRA_STREAM_QUALITY = "stream_quality"
        const val EXTRA_ERROR_TEXT = "error_text"
        const val EXTRA_USER_PAUSED = "user_paused"
        const val EXTRA_IS_BUFFERING = "is_buffering"
        const val EXTRA_IS_PLAYING = "is_playing"
        const val EXTRA_SLEEP_END_MS = "sleep_end_ms"
    }
}
