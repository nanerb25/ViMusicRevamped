package com.nanerbs25.vimusicrevamped.service

import android.os.Binder as AndroidBinder
import android.annotation.SuppressLint
import android.os.Build
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.database.SQLException
import android.graphics.Bitmap
import android.graphics.Color
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaDescription
import android.media.MediaMetadata
import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import android.net.Uri
import android.os.Handler
import android.text.format.DateUtils
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat.startForegroundService
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.core.text.isDigitsOnly
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.cache.CacheWriter
import com.nanerbs25.vimusicrevamped.utils.RangeHandlerDataSourceFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink.DefaultAudioProcessorChain
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ExtractorsFactory
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.models.PlayerResponse
import it.vfsfitvnm.innertube.models.Context as InnertubeContext
import it.vfsfitvnm.innertube.models.YouTubeClient
import it.vfsfitvnm.innertube.models.bodies.PlayerBody
import it.vfsfitvnm.innertube.requests.markPlaybackFailure
import it.vfsfitvnm.innertube.requests.player
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.MainActivity
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.enums.AudioQuality
import com.nanerbs25.vimusicrevamped.enums.ExoPlayerDiskCacheMaxSize
import com.nanerbs25.vimusicrevamped.enums.YouTubePlaybackClient
import com.nanerbs25.vimusicrevamped.utils.audioQualityKey
import com.nanerbs25.vimusicrevamped.models.Event
import com.nanerbs25.vimusicrevamped.models.QueuedMediaItem
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.transaction
import com.nanerbs25.vimusicrevamped.utils.InvincibleService
import com.nanerbs25.vimusicrevamped.providers.sponsorblock.SponsorBlock
import com.nanerbs25.vimusicrevamped.providers.sponsorblock.models.Segment
import com.nanerbs25.vimusicrevamped.utils.TimerJob
import com.nanerbs25.vimusicrevamped.utils.YouTubeRadio
import com.nanerbs25.vimusicrevamped.utils.activityPendingIntent
import com.nanerbs25.vimusicrevamped.utils.broadCastPendingIntent
import com.nanerbs25.vimusicrevamped.utils.exoPlayerDiskCacheMaxSizeKey
import com.nanerbs25.vimusicrevamped.utils.findNextMediaItemById
import kotlinx.coroutines.flow.firstOrNull
import com.nanerbs25.vimusicrevamped.utils.forcePlayFromBeginning
import com.nanerbs25.vimusicrevamped.utils.forceSeekToNext
import com.nanerbs25.vimusicrevamped.utils.forceSeekToPrevious
import com.nanerbs25.vimusicrevamped.utils.getEnum
import com.nanerbs25.vimusicrevamped.utils.intent
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid13
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid6
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid8
import com.nanerbs25.vimusicrevamped.utils.isInvincibilityEnabledKey
import com.nanerbs25.vimusicrevamped.utils.isShowingThumbnailInLockscreenKey
import com.nanerbs25.vimusicrevamped.utils.isVideoPlaybackExtraKey
import com.nanerbs25.vimusicrevamped.utils.isLocalMp3ExtraKey
import com.nanerbs25.vimusicrevamped.utils.playlistTasteNamePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTastePlayTimePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTasteSongPlayTimePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTasteSourceBrowseIdExtraKey
import com.nanerbs25.vimusicrevamped.utils.playlistTasteSourceNameExtraKey
import com.nanerbs25.vimusicrevamped.utils.mediaItems
import com.nanerbs25.vimusicrevamped.utils.persistentQueueKey
import com.nanerbs25.vimusicrevamped.utils.preferences
import com.nanerbs25.vimusicrevamped.utils.queueLoopEnabledKey
import com.nanerbs25.vimusicrevamped.utils.resumePlaybackWhenDeviceConnectedKey
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import com.nanerbs25.vimusicrevamped.utils.skipSilenceKey
import com.nanerbs25.vimusicrevamped.utils.timer
import com.nanerbs25.vimusicrevamped.utils.trackLoopEnabledKey
import com.nanerbs25.vimusicrevamped.utils.volumeNormalizationKey
import com.nanerbs25.vimusicrevamped.utils.youtubePlaybackClientKey
import kotlin.math.roundToInt
import kotlin.system.exitProcess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private data class CachedStreamUri(
    val uri: Uri,
    val expiresAtMillis: Long,
    val contentLength: Long?,
    val headers: Map<String, String>,
    val clientKey: String?
)

private data class ResolvedStreamUrl(
    val url: String,
    val expiresInSeconds: Long?,
    val contentLength: Long?,
    val headers: Map<String, String>,
    val clientKey: String?,
    val returnedVideoId: String? = null
)

private fun Throwable.hasHttpResponseCode(expectedCode: Int): Boolean {
    var current: Throwable? = this
    while (current != null) {
        if (current is InvalidResponseCodeException && current.responseCode == expectedCode) return true
        current = current.cause
    }
    return false
}

@kotlin.OptIn(ExperimentalCoroutinesApi::class)
@Suppress("DEPRECATION", "UnstableApiUsage")
class PlayerService : InvincibleService(), Player.Listener, PlaybackStatsListener.Callback,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private lateinit var mediaSession: MediaSession
    @androidx.media3.common.util.UnstableApi
    private lateinit var cache: SimpleCache
    private lateinit var player: ExoPlayer

    // Keep stream metadata with the signed URL so every ranged read is bounded to the remaining
    // content length, not just the first 512 KiB request.
    private val streamUrlCache = LinkedHashMap<String, CachedStreamUri>(64, 0.75f, true)
    private var errorRecoveryMediaId: String? = null

    private val stateBuilder
        get() = PlaybackState.Builder().setActions(
            PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_STOP or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SKIP_TO_QUEUE_ITEM or
                    PlaybackState.ACTION_SEEK_TO or
                    PlaybackState.ACTION_REWIND
        ).addCustomAction(
            /* action = */ "LIKE",
            /* name   = */ "Like",
            /* icon   = */ if (isLikedState.value) R.drawable.heart else R.drawable.heart_outline
        ).addCustomAction(
            /* action = */ "SHUFFLE",
            /* name   = */ if (player.shuffleModeEnabled) "Shuffle on" else "Shuffle off",
            /* icon   = */ if (player.shuffleModeEnabled) R.drawable.shuffle else R.drawable.shuffle_off
        )

    private val playbackStateMutex = Mutex()

    private val metadataBuilder = MediaMetadata.Builder()

    private var notificationManager: NotificationManager? = null

    private var timerJob: TimerJob? = null

    private var radio: YouTubeRadio? = null

    private lateinit var bitmapProvider: BitmapProvider

    private val coroutineScope = CoroutineScope(Dispatchers.IO) + Job()

    private var sponsorBlockJob: Job? = null
    private var sponsorSegments: List<Segment> = emptyList()

    private fun fetchSponsorSegments(videoId: String) {
        sponsorBlockJob?.cancel()
        sponsorSegments = emptyList()
        sponsorBlockJob = coroutineScope.launch(Dispatchers.IO) {
            runCatching {
                SponsorBlock.segments(videoId).onSuccess { segments ->
                    sponsorSegments = segments
                }
            }
        }
    }

    private fun checkSponsorBlock() {
        if (sponsorSegments.isEmpty() || !player.isPlaying) return
        val currentPositionSec = player.currentPosition / 1000f

        for (segment in sponsorSegments) {
            if (currentPositionSec >= segment.start && currentPositionSec < segment.end) {
                player.seekTo((segment.end * 1000).toLong())
                break
            }
        }
    }

    private var volumeNormalizationJob: Job? = null

    private var isPersistentQueueEnabled = false
    private var isShowingThumbnailInLockscreen = true
    override var isInvincibilityEnabled = false

    private var audioManager: AudioManager? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null

    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val binder = Binder()

    private var isNotificationStarted = false

    override val notificationId: Int
        get() = NotificationId

    private lateinit var notificationActionReceiver: NotificationActionReceiver

    private val mediaItemState = MutableStateFlow<MediaItem?>(null)
    private val isLikedState = mediaItemState
        .flatMapMerge { item ->
            item?.mediaId?.let { Database.likedAt(it).distinctUntilChanged() } ?: flowOf(null)
        }
        .map { it != null }
        .stateIn(coroutineScope, SharingStarted.Eagerly, false)


    override fun onBind(intent: Intent?): AndroidBinder {
        super.onBind(intent)
        return binder
    }

    override fun onCreate() {
        super.onCreate()

        bitmapProvider = BitmapProvider(
            bitmapSize = (256 * resources.displayMetrics.density).roundToInt(),
            colorProvider = { isSystemInDarkMode ->
                if (isSystemInDarkMode) Color.BLACK else Color.WHITE
            }
        )

        createNotificationChannel()

        preferences.registerOnSharedPreferenceChangeListener(this)

        val preferences = preferences
        isPersistentQueueEnabled = preferences.getBoolean(persistentQueueKey, false)
        isInvincibilityEnabled = preferences.getBoolean(isInvincibilityEnabledKey, false)
        isShowingThumbnailInLockscreen =
            preferences.getBoolean(isShowingThumbnailInLockscreenKey, false)

        val cacheEvictor = when (val size =
            preferences.getEnum(exoPlayerDiskCacheMaxSizeKey, ExoPlayerDiskCacheMaxSize.`2GB`)) {
            ExoPlayerDiskCacheMaxSize.Unlimited -> NoOpCacheEvictor()
            else -> LeastRecentlyUsedCacheEvictor(size.bytes)
        }

        // TODO: Remove in a future release
        val directory = cacheDir.resolve("exoplayer").also { directory ->
            if (directory.exists()) return@also

            directory.mkdir()

            cacheDir.listFiles()?.forEach { file ->
                if (file.isDirectory && file.name.length == 1 && file.name.isDigitsOnly() || file.extension == "uid") {
                    if (!file.renameTo(directory.resolve(file.name))) {
                        file.deleteRecursively()
                    }
                }
            }

            filesDir.resolve("coil").deleteRecursively()
        }
        cache = SimpleCache(directory, cacheEvictor, StandaloneDatabaseProvider(this))

        player = ExoPlayer.Builder(this, createRendersFactory(), createMediaSourceFactory())
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(50000, 100000, 2500, 5000)
                    .build()
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setUsePlatformDiagnostics(false)
            .build()

        player.repeatMode = when {
            preferences.getBoolean(trackLoopEnabledKey, false) -> Player.REPEAT_MODE_ONE
            preferences.getBoolean(queueLoopEnabledKey, true) -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }

        player.skipSilenceEnabled = preferences.getBoolean(skipSilenceKey, false)
        player.addListener(this)
        player.addAnalyticsListener(PlaybackStatsListener(false, this))

        maybeRestorePlayerQueue()

        mediaSession = MediaSession(baseContext, "PlayerService")
        mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
        mediaSession.setCallback(SessionCallback(player))
        mediaSession.setPlaybackState(stateBuilder.build())
        mediaSession.isActive = true

        coroutineScope.launch {
            isLikedState
                .onEach { withContext(Dispatchers.Main) { updatePlaybackState() } }
                .collect()
        }

        coroutineScope.launch(Dispatchers.Main) {
            while (true) {
                delay(1000)
                if (player.isPlaying) {
                    checkSponsorBlock()
                }
            }
        }

        notificationActionReceiver = NotificationActionReceiver(player)

        val filter = IntentFilter().apply {
            addAction(Action.play.value)
            addAction(Action.pause.value)
            addAction(Action.next.value)
            addAction(Action.previous.value)
            addAction(Action.shuffle.value)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(notificationActionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(notificationActionReceiver, filter)
        }

        maybeResumePlaybackWhenDeviceConnected()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.shouldBePlaying) {
            broadCastPendingIntent<NotificationDismissReceiver>().send()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        maybeSavePlayerQueue()

        preferences.unregisterOnSharedPreferenceChangeListener(this)

        player.removeListener(this)
        player.stop()
        player.release()

        unregisterReceiver(notificationActionReceiver)

        mediaSession.isActive = false
        mediaSession.release()
        cache.release()

        loudnessEnhancer?.release()

        coroutineScope.cancel()

        super.onDestroy()
    }

    override fun shouldBeInvincible(): Boolean {
        return !player.shouldBePlaying
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        if (bitmapProvider.setDefaultBitmap() && player.currentMediaItem != null) {
            notificationManager?.notify(NotificationId, notification())
        }
        super.onConfigurationChanged(newConfig)
    }

    override fun onPlaybackStatsReady(
        eventTime: AnalyticsListener.EventTime,
        playbackStats: PlaybackStats
    ) {
        val mediaItem =
            eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem

        val totalPlayTimeMs = playbackStats.totalPlayTimeMs

        mediaItem.mediaMetadata.extras?.let { extras ->
            val playlistBrowseId = extras.getString(playlistTasteSourceBrowseIdExtraKey)
            if (playlistBrowseId != null && totalPlayTimeMs > 5000) {
                val playTimeKey = playlistTastePlayTimePreferencePrefix + playlistBrowseId
                val editor = preferences.edit().putLong(
                    playTimeKey,
                    preferences.getLong(playTimeKey, 0L) + totalPlayTimeMs
                )
                val songPlayTimeKey = playlistTasteSongPlayTimePreferencePrefix + mediaItem.mediaId
                editor.putLong(
                    songPlayTimeKey,
                    preferences.getLong(songPlayTimeKey, 0L) + totalPlayTimeMs
                )
                extras.getString(playlistTasteSourceNameExtraKey)
                    ?.takeIf(String::isNotBlank)
                    ?.let { name ->
                        editor.putString(playlistTasteNamePreferencePrefix + playlistBrowseId, name)
                    }
                editor.apply()
            }
        }

        if (mediaItem.mediaMetadata.extras?.getBoolean(isLocalMp3ExtraKey) == true) return

        if (totalPlayTimeMs > 5000) {
            query {
                Database.incrementTotalPlayTimeMs(mediaItem.mediaId, totalPlayTimeMs)
            }
        }

        if (totalPlayTimeMs > 30000) {
            query {
                try {
                    Database.insert(
                        Event(
                            songId = mediaItem.mediaId,
                            timestamp = System.currentTimeMillis(),
                            playTime = totalPlayTimeMs
                        )
                    )
                } catch (_: SQLException) {
                }
            }
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        mediaItemState.update { mediaItem }

        if (mediaItem?.mediaId != errorRecoveryMediaId) errorRecoveryMediaId = null
        maybeRecoverPlaybackError()
        maybeNormalizeVolume()
        maybeProcessRadio()

        if (mediaItem == null) {
            bitmapProvider.listener?.invoke(null)
        } else if (mediaItem.mediaMetadata.artworkUri == bitmapProvider.lastUri) {
            bitmapProvider.listener?.invoke(bitmapProvider.lastBitmap)
        }

        mediaItem?.mediaId?.let { videoId ->
            val isVideo = mediaItem.mediaMetadata.extras?.getBoolean(isVideoPlaybackExtraKey) == true
            preloadFullSongToCache(videoId, isVideo)
            fetchSponsorSegments(videoId)
        }

        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
            updateMediaSessionQueue(player.currentTimeline)
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
            updateMediaSessionQueue(timeline)
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        super.onPlaybackStateChanged(playbackState)

        // A successful re-prepare is a fresh opportunity to recover from a later stream failure.
        if (playbackState == Player.STATE_READY) errorRecoveryMediaId = null
    }

    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)

        val mediaId = player.currentMediaItem?.mediaId ?: return
        if (player.currentMediaItem?.mediaMetadata?.extras?.getBoolean(isLocalMp3ExtraKey) == true) return
        if (errorRecoveryMediaId == mediaId) return

        // Signed YouTube URLs can fail partway through a track. Evict the URL before preparing
        // again so the resolver requests a fresh stream instead of retrying the same expired URL.
        errorRecoveryMediaId = mediaId
        val failedClientKey = synchronized(streamUrlCache) {
            streamUrlCache.remove(mediaId)?.clientKey
        }
        if (error.hasHttpResponseCode(403) || error.hasHttpResponseCode(410)) {
            failedClientKey?.let { Innertube.markPlaybackFailure(mediaId, it) }
        }

        player.prepare()
        player.play()
    }

    private fun updateMediaSessionQueue(timeline: Timeline) {
        val builder = MediaDescription.Builder()

        val currentMediaItemIndex = player.currentMediaItemIndex
        val lastIndex = timeline.windowCount - 1
        var startIndex = currentMediaItemIndex - 7
        var endIndex = currentMediaItemIndex + 7

        if (startIndex < 0) {
            endIndex -= startIndex
        }

        if (endIndex > lastIndex) {
            startIndex -= (endIndex - lastIndex)
            endIndex = lastIndex
        }

        startIndex = startIndex.coerceAtLeast(0)

        mediaSession.setQueue(
            List(endIndex - startIndex + 1) { index ->
                val mediaItem = timeline.getWindow(index + startIndex, Timeline.Window()).mediaItem
                MediaSession.QueueItem(
                    builder
                        .setMediaId(mediaItem.mediaId)
                        .setTitle(mediaItem.mediaMetadata.title)
                        .setSubtitle(mediaItem.mediaMetadata.artist)
                        .setIconUri(mediaItem.mediaMetadata.artworkUri)
                        .build(),
                    (index + startIndex).toLong()
                )
            }
        )
    }

    private fun maybeRecoverPlaybackError() {
        if (player.playerError != null) {
            player.prepare()
        }
    }

    private fun maybeProcessRadio() {
        radio?.let { radio ->
            if (player.mediaItemCount - player.currentMediaItemIndex <= 3) {
                coroutineScope.launch(Dispatchers.Main) {
                    player.addMediaItems(radio.process())
                }
            }
        }
    }

    private fun maybeSavePlayerQueue() {
        if (!isPersistentQueueEnabled) return

        val mediaItems = player.currentTimeline.mediaItems
        val mediaItemIndex = player.currentMediaItemIndex
        val mediaItemPosition = player.currentPosition

        mediaItems.mapIndexed { index, mediaItem ->
            QueuedMediaItem(
                mediaItem = mediaItem,
                position = if (index == mediaItemIndex) mediaItemPosition else null
            )
        }.let { queuedMediaItems ->
            query {
                Database.clearQueue()
                Database.insert(queuedMediaItems)
            }
        }
    }

    private fun maybeRestorePlayerQueue() {
        if (!isPersistentQueueEnabled) return

        query {
            val queuedSong = Database.queue()
            Database.clearQueue()

            if (queuedSong.isEmpty()) return@query

            val index = queuedSong.indexOfFirst { it.position != null }.coerceAtLeast(0)

            runBlocking(Dispatchers.Main) {
                player.setMediaItems(
                    queuedSong.map { mediaItem ->
                        mediaItem.mediaItem.buildUpon()
                            .setUri(mediaItem.mediaItem.mediaId)
                            .setCustomCacheKey(mediaItem.mediaItem.mediaId)
                            .build().apply {
                                mediaMetadata.extras?.putBoolean("isFromPersistentQueue", true)
                            }
                    },
                    index,
                    queuedSong[index].position ?: C.TIME_UNSET
                )
                player.prepare()

                isNotificationStarted = true
                startForegroundService(this@PlayerService, intent<PlayerService>())
                startForeground(NotificationId, notification())
            }
        }
    }

    private fun maybeNormalizeVolume() {
        if (!preferences.getBoolean(volumeNormalizationKey, false)) {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
            loudnessEnhancer = null
            volumeNormalizationJob?.cancel()
            player.volume = 1f
            return
        }

        if (loudnessEnhancer == null) {
            loudnessEnhancer = runCatching {
                LoudnessEnhancer(player.audioSessionId)
            }.getOrNull() ?: return
        }

        player.currentMediaItem?.mediaId?.let { songId ->
            volumeNormalizationJob?.cancel()
            volumeNormalizationJob = coroutineScope.launch(Dispatchers.Main) {
                Database.loudnessDb(songId).cancellable().collectLatest { loudnessDb ->
                    try {
                        loudnessEnhancer?.setTargetGain(-((loudnessDb ?: 0f) * 100).toInt() + 500)
                        loudnessEnhancer?.enabled = true
                    } catch (_: Exception) { }
                }
            }
        }
    }

    private fun maybeShowSongCoverInLockScreen() {
        val bitmap =
            if (isAtLeastAndroid13 || isShowingThumbnailInLockscreen) bitmapProvider.bitmap else null

        metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, bitmap)

        if (isAtLeastAndroid13 && player.currentMediaItemIndex == 0) {
            metadataBuilder.putText(
                MediaMetadata.METADATA_KEY_TITLE,
                "${player.mediaMetadata.title} "
            )
        }

        mediaSession.setMetadata(metadataBuilder.build())
    }

    @SuppressLint("NewApi")
    private fun maybeResumePlaybackWhenDeviceConnected() {
        if (!isAtLeastAndroid6) return

        if (preferences.getBoolean(resumePlaybackWhenDeviceConnectedKey, false)) {
            if (audioManager == null) {
                audioManager = getSystemService(AUDIO_SERVICE) as AudioManager?
            }

            audioDeviceCallback = object : AudioDeviceCallback() {
                private fun canPlayMusic(audioDeviceInfo: AudioDeviceInfo): Boolean {
                    if (!audioDeviceInfo.isSink) return false

                    return audioDeviceInfo.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                            audioDeviceInfo.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                            audioDeviceInfo.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                            audioDeviceInfo.type == AudioDeviceInfo.TYPE_USB_HEADSET
                }

                override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) {
                    if (!player.isPlaying && addedDevices.any(::canPlayMusic)) {
                        player.play()
                    }
                }

                override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) = Unit
            }

            audioManager?.registerAudioDeviceCallback(audioDeviceCallback, handler)

        } else {
            audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
            audioDeviceCallback = null
        }
    }

    private fun sendOpenEqualizerIntent() {
        sendBroadcast(
            Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            }
        )
    }

    private fun sendCloseEqualizerIntent() {
        sendBroadcast(
            Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
            }
        )
    }

    private fun updatePlaybackState() = coroutineScope.launch {
        playbackStateMutex.withLock {
            withContext(Dispatchers.Main) {
                mediaSession.setPlaybackState(
                    stateBuilder
                        .setState(player.androidPlaybackState, player.currentPosition, 1f)
                        .setBufferedPosition(player.bufferedPosition)
                        .build()
                )
            }
        }
    }

    private val Player.androidPlaybackState: Int
        get() = when (playbackState) {
            Player.STATE_BUFFERING -> if (playWhenReady) PlaybackState.STATE_BUFFERING else PlaybackState.STATE_PAUSED
            Player.STATE_READY -> if (playWhenReady) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
            Player.STATE_ENDED -> PlaybackState.STATE_STOPPED
            Player.STATE_IDLE -> PlaybackState.STATE_NONE
            else -> PlaybackState.STATE_NONE
        }

    override fun onEvents(player: Player, events: Player.Events) {
        if (player.duration != C.TIME_UNSET) {
            mediaSession.setMetadata(
                metadataBuilder
                    .putText(MediaMetadata.METADATA_KEY_TITLE, player.mediaMetadata.title)
                    .putText(MediaMetadata.METADATA_KEY_ARTIST, player.mediaMetadata.artist)
                    .putText(MediaMetadata.METADATA_KEY_ALBUM, player.mediaMetadata.albumTitle)
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, player.duration)
                    .build()
            )
        }

        updatePlaybackState()

        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED
            )
        ) {
            val notification = notification()

            if (notification == null) {
                isNotificationStarted = false
                makeInvincible(false)
                stopForeground(Service.STOP_FOREGROUND_DETACH)
                sendCloseEqualizerIntent()
                notificationManager?.cancel(NotificationId)
                return
            }

            if (player.shouldBePlaying && !isNotificationStarted) {
                isNotificationStarted = true
                startForegroundService(this@PlayerService, intent<PlayerService>())
                startForeground(NotificationId, notification)
                makeInvincible(false)
                sendOpenEqualizerIntent()
            } else {
                if (!player.shouldBePlaying) {
                    isNotificationStarted = false
                    stopForeground(Service.STOP_FOREGROUND_DETACH)
                    makeInvincible(true)
                    sendCloseEqualizerIntent()
                }
                notificationManager?.notify(NotificationId, notification)
            }
        }
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        when (key) {
            youtubePlaybackClientKey -> synchronized(streamUrlCache) {
                streamUrlCache.clear()
            }

            persistentQueueKey -> if (sharedPreferences != null) {
                isPersistentQueueEnabled =
                    sharedPreferences.getBoolean(key, isPersistentQueueEnabled)
            }

            volumeNormalizationKey -> maybeNormalizeVolume()

            resumePlaybackWhenDeviceConnectedKey -> maybeResumePlaybackWhenDeviceConnected()

            isInvincibilityEnabledKey -> if (sharedPreferences != null) {
                isInvincibilityEnabled =
                    sharedPreferences.getBoolean(key, isInvincibilityEnabled)
            }

            skipSilenceKey -> if (sharedPreferences != null) {
                player.skipSilenceEnabled = sharedPreferences.getBoolean(key, false)
            }

            isShowingThumbnailInLockscreenKey -> {
                if (sharedPreferences != null) {
                    isShowingThumbnailInLockscreen = sharedPreferences.getBoolean(key, true)
                }
                maybeShowSongCoverInLockScreen()
            }

            trackLoopEnabledKey, queueLoopEnabledKey -> {
                player.repeatMode = when {
                    preferences.getBoolean(trackLoopEnabledKey, false) -> Player.REPEAT_MODE_ONE
                    preferences.getBoolean(queueLoopEnabledKey, true) -> Player.REPEAT_MODE_ALL
                    else -> Player.REPEAT_MODE_OFF
                }
            }
        }
    }

    private fun play() {
        if (player.playerError != null) player.prepare()
        else if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition(0)
        else player.play()
    }

    override fun notification(): Notification? {
        if (player.currentMediaItem == null) return null

        val playIntent = Action.play.pendingIntent
        val pauseIntent = Action.pause.pendingIntent
        val nextIntent = Action.next.pendingIntent
        val prevIntent = Action.previous.pendingIntent
        val shuffleIntent = Action.shuffle.pendingIntent

        val mediaMetadata = player.mediaMetadata

        val builder = if (isAtLeastAndroid8) {
            Notification.Builder(applicationContext, NotificationChannelId)
        } else {
            Notification.Builder(applicationContext)
        }
            .setContentTitle(mediaMetadata.title)
            .setContentText(mediaMetadata.artist)
            .setSubText(player.playerError?.message)
            .setLargeIcon(bitmapProvider.bitmap)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setSmallIcon(player.playerError?.let { R.drawable.alert_circle }
                ?: R.drawable.app_icon)
            .setOngoing(false)
            .setContentIntent(activityPendingIntent<MainActivity>(
                flags = PendingIntent.FLAG_UPDATE_CURRENT
            ) {
                putExtra("expandPlayerBottomSheet", true)
            })
            .setDeleteIntent(broadCastPendingIntent<NotificationDismissReceiver>())
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setStyle(
                Notification.MediaStyle()
                    .setShowActionsInCompactView(0, 1, 2)
                    .setMediaSession(mediaSession.sessionToken)
            )
            .addAction(R.drawable.play_skip_back, "Skip back", prevIntent)
            .addAction(
                if (player.shouldBePlaying) R.drawable.pause else R.drawable.play,
                if (player.shouldBePlaying) "Pause" else "Play",
                if (player.shouldBePlaying) pauseIntent else playIntent
            )
            .addAction(R.drawable.play_skip_forward, "Skip forward", nextIntent)
            .addAction(
                if (player.shuffleModeEnabled) R.drawable.shuffle else R.drawable.shuffle_off,
                if (player.shuffleModeEnabled) "Shuffle on" else "Shuffle off",
                shuffleIntent
            )

        bitmapProvider.load(mediaMetadata.artworkUri) { bitmap ->
            maybeShowSongCoverInLockScreen()
            notificationManager?.notify(NotificationId, builder.setLargeIcon(bitmap).build())
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        notificationManager = getSystemService()

        if (!isAtLeastAndroid8) return

        notificationManager?.run {
            if (getNotificationChannel(NotificationChannelId) == null) {
                createNotificationChannel(
                    NotificationChannel(
                        NotificationChannelId,
                        "Now playing",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        setSound(null, null)
                        enableLights(false)
                        enableVibration(false)
                    }
                )
            }

            if (getNotificationChannel(SleepTimerNotificationChannelId) == null) {
                createNotificationChannel(
                    NotificationChannel(
                        SleepTimerNotificationChannelId,
                        "Sleep timer",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        setSound(null, null)
                        enableLights(false)
                        enableVibration(false)
                    }
                )
            }
        }
    }

    private val cacheRetryMap = LinkedHashMap<String, Int>(32, 0.75f, true)

    private class VerifyingCacheDataSource(
        private val delegate: DataSource,
        private val onCorruptedCache: (key: String) -> Unit
    ) : DataSource by delegate {
        private var currentKey: String? = null

        override fun open(dataSpec: DataSpec): Long {
            currentKey = dataSpec.key
            return try {
                delegate.open(dataSpec)
            } catch (error: java.io.IOException) {
                currentKey?.let(onCorruptedCache)
                throw error
            }
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            return try {
                delegate.read(buffer, offset, length)
            } catch (error: java.io.IOException) {
                currentKey?.let(onCorruptedCache)
                throw error
            }
        }
    }

    private fun createBaseCacheDataSource(): CacheDataSource.Factory {
        return CacheDataSource.Factory()
            .setCache(cache)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            .setCacheKeyFactory { dataSpec ->
                dataSpec.key ?: dataSpec.uri.toString()
            }
            .setUpstreamDataSourceFactory(
                RangeHandlerDataSourceFactory(
                    DefaultDataSource.Factory(
                        this@PlayerService,
                        DefaultHttpDataSource.Factory()
                            .setConnectTimeoutMs(30000)
                            .setReadTimeoutMs(30000)
                            .setAllowCrossProtocolRedirects(true)
                            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; rv:91.0) Gecko/20100101 Firefox/91.0")
                    )
                )
            )
    }

    private fun createCacheDataSource(): DataSource.Factory {
        val baseFactory = createBaseCacheDataSource()
        return DataSource.Factory {
            VerifyingCacheDataSource(
                delegate = baseFactory.createDataSource(),
                onCorruptedCache = { key ->
                    runCatching { cache.removeResource(key) }
                    synchronized(streamUrlCache) { streamUrlCache.remove(key) }
                }
            )
        }
    }

    private fun cachedStreamUri(videoId: String): CachedStreamUri? = synchronized(streamUrlCache) {
        val cached = streamUrlCache[videoId] ?: return@synchronized null
        if (cached.expiresAtMillis <= System.currentTimeMillis()) {
            streamUrlCache.remove(videoId)
            null
        } else {
            cached
        }
    }

    private fun cacheStreamUri(
        videoId: String,
        uri: Uri,
        expiresInSeconds: Long?,
        contentLength: Long?,
        headers: Map<String, String>,
        clientKey: String?
    ) = synchronized(streamUrlCache) {
        val now = System.currentTimeMillis()
        val expirySeconds = uri.getQueryParameter("expire")?.toLongOrNull()
        // Prefer the URL's absolute expiry, then the player response TTL.
        // If neither is available, use a conservative short TTL.
        val expiry = expirySeconds?.let { it * 1000L - 30_000L }
            ?: expiresInSeconds?.let { now + it * 1000L - 30_000L }
            ?: (now + 3 * 60_000L)
        streamUrlCache[videoId] = CachedStreamUri(uri, expiry, contentLength, headers, clientKey)
        while (streamUrlCache.size > 64) {
            streamUrlCache.entries.iterator().run {
                if (hasNext()) { next(); remove() }
            }
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun preloadFullSongToCache(videoId: String, isVideoPlayback: Boolean) {
        val streamCacheKey = if (isVideoPlayback) "$videoId:video" else videoId

        coroutineScope.launch(Dispatchers.IO) {
            val cachedStream = ensureStreamUrlCached(videoId, isVideoPlayback) ?: return@launch
            val contentLength = cachedStream.contentLength ?: return@launch

            if (cache.isCached(streamCacheKey, 0, contentLength)) return@launch

            runCatching {
                val cacheDataSource = createBaseCacheDataSource().createDataSource()
                val dataSpec = DataSpec.Builder()
                    .setUri(cachedStream.uri)
                    .setKey(streamCacheKey)
                    .setHttpRequestHeaders(cachedStream.headers)
                    .build()

                val cacheWriter = CacheWriter(
                    cacheDataSource,
                    dataSpec,
                    null,
                    null
                )
                cacheWriter.cache()
            }
        }
    }

    private fun isNetworkSlowOrPoor(): Boolean {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return false
        val activeNetwork = connectivityManager.activeNetwork ?: return true
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return true
        val isMetered = !capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val hasCellular = capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR)
        val downlinkKbps = capabilities.linkDownstreamBandwidthKbps
        return isMetered || hasCellular || (downlinkKbps in 1..800)
    }

    private suspend fun ensureStreamUrlCached(videoId: String, isVideoPlayback: Boolean): CachedStreamUri? {
        val streamCacheKey = if (isVideoPlayback) "$videoId:video" else videoId
        val audioQuality = preferences.getEnum(audioQualityKey, AudioQuality.Auto)
        val isLowQualityPreferred = audioQuality == AudioQuality.Low || (audioQuality == AudioQuality.Auto && isNetworkSlowOrPoor())

        if (!isLowQualityPreferred && !isVideoPlayback) {
            val format = runCatching { Database.format(videoId).firstOrNull() }.getOrNull()
            if (format != null && (format.bitrate ?: 0L) <= 80_000L) {
                runCatching { cache.removeResource(streamCacheKey) }
                synchronized(streamUrlCache) { streamUrlCache.remove(streamCacheKey) }
            }
        }

        cachedStreamUri(streamCacheKey)?.let { return it }

        val mediaItem = withContext(Dispatchers.Main) {
            player.findNextMediaItemById(videoId)
        }

        val playbackClient = preferences.getEnum(
            youtubePlaybackClientKey,
            YouTubePlaybackClient.Auto
        )
        val clientOverride = when (playbackClient) {
            YouTubePlaybackClient.Auto -> null
            YouTubePlaybackClient.VisionOS -> InnertubeContext.DefaultVisionOS
            YouTubePlaybackClient.AndroidVR -> InnertubeContext.DefaultAndroidVR
            YouTubePlaybackClient.AndroidVRLegacy -> InnertubeContext.DefaultAndroidVRLegacy
            YouTubePlaybackClient.IOSProducer -> InnertubeContext.DefaultIOSProducer
        }
        val playerBody = PlayerBody(videoId = videoId)

        val urlResult = Innertube.player(playerBody, clientOverride = clientOverride)

        val resolvedStream = urlResult?.mapCatching { body ->
            when (val status = body.playabilityStatus?.status) {
                "OK" -> {
                    val format = if (isVideoPlayback) {
                        body.streamingData?.highestQualityVideoFormat
                    } else {
                        val combined = body.streamingData?.adaptiveFormats.orEmpty() + body.streamingData?.formats.orEmpty()
                        val audioFormats = combined.filter { !it.url.isNullOrBlank() && it.mimeType.startsWith("audio/") }
                        if (isLowQualityPreferred) {
                            audioFormats.filter { (it.bitrate ?: 0L) <= 80_000L }.maxByOrNull { it.bitrate ?: 0L }
                                ?: audioFormats.minByOrNull { it.bitrate ?: Long.MAX_VALUE }
                                ?: body.streamingData?.highestQualityFormat
                        } else {
                            body.streamingData?.highestQualityFormat
                                ?: audioFormats.maxByOrNull { it.bitrate ?: 0L }
                        }
                    }

                    format?.let { fmt ->
                        if (mediaItem?.mediaMetadata?.extras?.getString("durationText") == null) {
                            fmt.approxDurationMs?.div(1000)
                                ?.let(DateUtils::formatElapsedTime)?.removePrefix("0")
                                ?.let { durationText ->
                                    mediaItem?.mediaMetadata?.extras?.putString(
                                        "durationText",
                                        durationText
                                    )
                                    Database.updateDurationText(videoId, durationText)
                                }
                        }

                        transaction {
                            runCatching {
                                if (!isVideoPlayback) {
                                    mediaItem?.let(Database::insert)

                                    Database.insert(
                                        com.nanerbs25.vimusicrevamped.models.Format(
                                            songId = videoId,
                                            itag = fmt.itag,
                                            mimeType = fmt.mimeType,
                                            bitrate = fmt.bitrate,
                                            loudnessDb = body.playerConfig?.audioConfig?.normalizedLoudnessDb,
                                            contentLength = fmt.contentLength,
                                            lastModified = fmt.lastModified
                                        )
                                    )
                                }
                            }
                        }

                        ResolvedStreamUrl(
                            url = fmt.url ?: throw PlayableFormatNotFoundException(),
                            expiresInSeconds = body.streamingData?.expiresInSeconds,
                            contentLength = fmt.contentLength,
                            headers = body.streamHeaders,
                            clientKey = body.clientKey,
                            returnedVideoId = body.videoDetails?.videoId
                        )
                    } ?: throw PlayableFormatNotFoundException()
                }

                "UNPLAYABLE" -> throw UnplayableException()
                "LOGIN_REQUIRED" -> throw LoginRequiredException()
                else -> throw PlaybackException(
                    status,
                    null,
                    PlaybackException.ERROR_CODE_REMOTE_ERROR
                )
            }
        }?.getOrNull() ?: return null

        val uri = resolvedStream.url.toUri()
        cacheStreamUri(
            videoId = streamCacheKey,
            uri = uri,
            expiresInSeconds = resolvedStream.expiresInSeconds,
            contentLength = resolvedStream.contentLength,
            headers = resolvedStream.headers,
            clientKey = resolvedStream.clientKey
        )
        resolvedStream.returnedVideoId?.takeIf { it != videoId }?.let { returnedId ->
            cacheStreamUri(
                videoId = if (isVideoPlayback) "$returnedId:video" else returnedId,
                uri = uri,
                expiresInSeconds = resolvedStream.expiresInSeconds,
                contentLength = resolvedStream.contentLength,
                headers = resolvedStream.headers,
                clientKey = resolvedStream.clientKey
            )
        }
        return cachedStreamUri(streamCacheKey)
    }

    private fun createDataSourceFactory(): DataSource.Factory {
        fun DataSpec.ranged(
            contentLength: Long?,
            headers: Map<String, String>
        ): DataSpec {
            val spec = if (headers.isEmpty()) this else withAdditionalHeaders(headers)
            if (contentLength == null) return spec

            val remaining = contentLength - position
            if (remaining <= 0L) return spec

            return spec.subrange(0, remaining)
        }

        return ResolvingDataSource.Factory(createCacheDataSource()) { dataSpec ->
            if (dataSpec.uri.scheme == "content" || dataSpec.uri.scheme == "file") {
                return@Factory dataSpec
            }

            val videoId = dataSpec.key ?: error("A key must be set")
            val mediaItem = runBlocking(Dispatchers.Main) {
                player.findNextMediaItemById(videoId)
            }
            val isVideoPlayback = mediaItem
                ?.mediaMetadata
                ?.extras
                ?.getBoolean(isVideoPlaybackExtraKey) == true
            val streamCacheKey = if (isVideoPlayback) "$videoId:video" else videoId

            val reqLength = if (dataSpec.length > 0) dataSpec.length else 1L
            val cacheKey = if (isVideoPlayback) streamCacheKey else videoId
            val isFullyCached = cache.isCached(cacheKey, dataSpec.position, reqLength)

            if (isFullyCached) {
                val dummyUri = Uri.parse("https://music.youtube.com/watch?v=$videoId")
                return@Factory dataSpec.withUri(dummyUri)
            }

            val attempts = synchronized(cacheRetryMap) { cacheRetryMap[videoId] ?: 0 }

            var cachedStream = cachedStreamUri(streamCacheKey)
            if (cachedStream == null) {
                cachedStream = runBlocking(Dispatchers.IO) {
                    runCatching { ensureStreamUrlCached(videoId, isVideoPlayback) }.getOrNull()
                }
            }

            if (cachedStream != null) {
                synchronized(cacheRetryMap) { cacheRetryMap.remove(videoId) }
                dataSpec
                    .withUri(cachedStream.uri)
                    .ranged(cachedStream.contentLength, cachedStream.headers)
            } else if (attempts < 2) {
                synchronized(cacheRetryMap) { cacheRetryMap[videoId] = attempts + 1 }
                runCatching { cache.removeResource(streamCacheKey) }
                synchronized(streamUrlCache) { streamUrlCache.remove(streamCacheKey) }

                val retryStream = runBlocking(Dispatchers.IO) {
                    runCatching { ensureStreamUrlCached(videoId, isVideoPlayback) }.getOrNull()
                }

                if (retryStream != null) {
                    dataSpec
                        .withUri(retryStream.uri)
                        .ranged(retryStream.contentLength, retryStream.headers)
                } else {
                    val dummyUri = Uri.parse("https://music.youtube.com/watch?v=$videoId")
                    dataSpec.withUri(dummyUri)
                }
            } else {
                synchronized(cacheRetryMap) { cacheRetryMap.remove(videoId) }
                throw PlaybackException("Playback failed after cache verifier retries", null, PlaybackException.ERROR_CODE_REMOTE_ERROR)
            }
        }
    }

    private fun createMediaSourceFactory(): MediaSource.Factory {
        return DefaultMediaSourceFactory(createDataSourceFactory(), createExtractorsFactory())
    }

    private fun createExtractorsFactory(): ExtractorsFactory {
        return DefaultExtractorsFactory()
    }

    private fun createRendersFactory(): RenderersFactory {
        val audioSink = DefaultAudioSink.Builder()
            .setEnableFloatOutput(false)
            .setEnableAudioTrackPlaybackParams(false)
            .setOffloadMode(DefaultAudioSink.OFFLOAD_MODE_DISABLED)
            .setAudioProcessorChain(
                DefaultAudioProcessorChain(
                    SonicAudioProcessor()
                )
            )
            .build()

        return object : DefaultRenderersFactory(this) {
            @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
                enableOffload: Boolean,
            ): AudioSink = audioSink
        }
    }

    inner class Binder : AndroidBinder() {
        val player: ExoPlayer
            get() = this@PlayerService.player

        val cache: Cache
            get() = this@PlayerService.cache

        val mediaSession
            get() = this@PlayerService.mediaSession

        val sleepTimerMillisLeft: StateFlow<Long?>?
            get() = timerJob?.millisLeft

        private var radioJob: Job? = null

        var isLoadingRadio by mutableStateOf(false)
            private set

        fun setBitmapListener(listener: ((Bitmap?) -> Unit)?) {
            bitmapProvider.listener = listener
        }

        fun startSleepTimer(delayMillis: Long) {
            timerJob?.cancel()

            timerJob = coroutineScope.timer(delayMillis) {
                val notification = NotificationCompat
                    .Builder(this@PlayerService, SleepTimerNotificationChannelId)
                    .setContentTitle("Sleep timer ended")
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(true)
                    .setSmallIcon(R.drawable.app_icon)
                    .build()

                notificationManager?.notify(SleepTimerNotificationId, notification)

                stopSelf()
                exitProcess(0)
            }
        }

        fun cancelSleepTimer() {
            timerJob?.cancel()
            timerJob = null
        }

        fun setupRadio(endpoint: NavigationEndpoint.Endpoint.Watch?) =
            startRadio(endpoint = endpoint, justAdd = true)

        fun playRadio(endpoint: NavigationEndpoint.Endpoint.Watch?) =
            startRadio(endpoint = endpoint, justAdd = false)

        private fun startRadio(endpoint: NavigationEndpoint.Endpoint.Watch?, justAdd: Boolean) {
            radioJob?.cancel()
            radio = null
            YouTubeRadio(
                endpoint?.videoId,
                endpoint?.playlistId,
                endpoint?.playlistSetVideoId,
                endpoint?.params
            ).let {
                isLoadingRadio = true
                radioJob = coroutineScope.launch(Dispatchers.Main) {
                    if (justAdd) {
                        player.addMediaItems(it.process().drop(1))
                    } else {
                        player.forcePlayFromBeginning(it.process())
                    }
                    radio = it
                    isLoadingRadio = false
                }
            }
        }

        fun stopRadio() {
            isLoadingRadio = false
            radioJob?.cancel()
            radio = null
        }
    }

    private inner class SessionCallback(private val player: Player) : MediaSession.Callback() {
        override fun onPlay() = play()
        override fun onPause() = player.pause()
        override fun onSkipToPrevious() = runCatching(player::forceSeekToPrevious).let { }
        override fun onSkipToNext() = runCatching(player::forceSeekToNext).let { }
        override fun onSeekTo(pos: Long) = player.seekTo(pos)
        override fun onStop() = player.pause()
        override fun onRewind() = player.seekToDefaultPosition()
        override fun onSkipToQueueItem(id: Long) = runCatching { player.seekToDefaultPosition(id.toInt()) }.let { }
        override fun onCustomAction(action: String, extras: Bundle?) {
            super.onCustomAction(action, extras)
            when (action) {
                "LIKE" -> mediaItemState.value?.let { mediaItem ->
                    transaction {
                        Database.like(
                            mediaItem.mediaId,
                            if (isLikedState.value) null else System.currentTimeMillis()
                        )
                    }
                }

                "SHUFFLE" -> {
                    player.shuffleModeEnabled = !player.shuffleModeEnabled
                    updatePlaybackState()
                }
            }
        }
    }

    private inner class NotificationActionReceiver(private val player: Player) : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Action.pause.value -> player.pause()
                Action.play.value -> play()
                Action.next.value -> player.forceSeekToNext()
                Action.previous.value -> player.forceSeekToPrevious()
                Action.shuffle.value -> player.shuffleModeEnabled = !player.shuffleModeEnabled
            }
        }
    }

    class NotificationDismissReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            context.stopService(context.intent<PlayerService>())
        }
    }

    @JvmInline
    private value class Action(val value: String) {
        context(Context)
        val pendingIntent: PendingIntent
            get() = PendingIntent.getBroadcast(
                this@Context,
                100,
                Intent(value).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT.or(if (isAtLeastAndroid6) PendingIntent.FLAG_IMMUTABLE else 0)
            )

        companion object {
            val pause = Action("com.nanerbs25.vimusicrevamped.pause")
            val play = Action("com.nanerbs25.vimusicrevamped.play")
            val next = Action("com.nanerbs25.vimusicrevamped.next")
            val previous = Action("com.nanerbs25.vimusicrevamped.previous")
            val shuffle = Action("com.nanerbs25.vimusicrevamped.shuffle")
        }
    }

    private companion object {
        const val NotificationId = 1001
        const val NotificationChannelId = "default_channel_id"

        const val SleepTimerNotificationId = 1002
        const val SleepTimerNotificationChannelId = "sleep_timer_channel_id"
    }
}
