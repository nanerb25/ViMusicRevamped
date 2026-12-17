@file:Suppress("SpellCheckingInspection")
@file:OptIn(androidx.media3.common.util.UnstableApi::class, ExperimentalCoroutinesApi::class)

package com.nanerbs25.vimusicrevamped.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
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
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Binder as AndroidBinder
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.text.format.DateUtils
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat.startForegroundService
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.core.text.isDigitsOnly
import androidx.compose.runtime.Stable
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheKeyFactory
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink.DefaultAudioProcessorChain
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.CompositeMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaPeriod
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ExtractorsFactory
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.MainActivity
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.enums.AudioQuality
import com.nanerbs25.vimusicrevamped.enums.ExoPlayerDiskCacheMaxSize
import com.nanerbs25.vimusicrevamped.enums.YouTubePlaybackClient
import com.nanerbs25.vimusicrevamped.models.Event
import com.nanerbs25.vimusicrevamped.models.Format
import com.nanerbs25.vimusicrevamped.models.QueuedMediaItem
import com.nanerbs25.vimusicrevamped.providers.sponsorblock.SponsorBlock
import com.nanerbs25.vimusicrevamped.providers.sponsorblock.models.Segment
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.transaction
import com.nanerbs25.vimusicrevamped.utils.InvincibleService
import com.nanerbs25.vimusicrevamped.utils.RangeHandlerDataSourceFactory
import com.nanerbs25.vimusicrevamped.utils.TimerJob
import com.nanerbs25.vimusicrevamped.utils.YouTubeRadio
import com.nanerbs25.vimusicrevamped.utils.activityPendingIntent
import com.nanerbs25.vimusicrevamped.utils.audioQualityKey
import com.nanerbs25.vimusicrevamped.utils.broadCastPendingIntent
import com.nanerbs25.vimusicrevamped.utils.exoPlayerDiskCacheMaxSizeKey
import com.nanerbs25.vimusicrevamped.utils.findNextMediaItemById
import com.nanerbs25.vimusicrevamped.utils.forcePlayFromBeginning
import com.nanerbs25.vimusicrevamped.utils.forceSeekToNext
import com.nanerbs25.vimusicrevamped.utils.forceSeekToPrevious
import com.nanerbs25.vimusicrevamped.utils.getEnum
import com.nanerbs25.vimusicrevamped.utils.intent
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid13
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid6
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid8
import com.nanerbs25.vimusicrevamped.utils.isInvincibilityEnabledKey
import com.nanerbs25.vimusicrevamped.utils.isLocalMp3ExtraKey
import com.nanerbs25.vimusicrevamped.utils.isShowingThumbnailInLockscreenKey
import com.nanerbs25.vimusicrevamped.utils.isVideoPlaybackExtraKey
import com.nanerbs25.vimusicrevamped.utils.mediaItems
import com.nanerbs25.vimusicrevamped.utils.persistentQueueKey
import com.nanerbs25.vimusicrevamped.utils.playingFromTypeExtraKey
import com.nanerbs25.vimusicrevamped.utils.playlistTasteNamePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTastePlayTimePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTasteSongPlayTimePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTasteSourceBrowseIdExtraKey
import com.nanerbs25.vimusicrevamped.utils.playlistTasteSourceNameExtraKey
import com.nanerbs25.vimusicrevamped.utils.preferences
import com.nanerbs25.vimusicrevamped.utils.queueLoopEnabledKey
import com.nanerbs25.vimusicrevamped.utils.resumePlaybackWhenDeviceConnectedKey
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import com.nanerbs25.vimusicrevamped.utils.skipSilenceKey
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import com.nanerbs25.vimusicrevamped.utils.timer
import com.nanerbs25.vimusicrevamped.utils.trackLoopEnabledKey
import com.nanerbs25.vimusicrevamped.utils.volumeNormalizationKey
import com.nanerbs25.vimusicrevamped.utils.youtubePlaybackClientKey
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.Context as InnertubeContext
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.models.PlayerResponse
import it.vfsfitvnm.innertube.models.bodies.PlayerBody
import it.vfsfitvnm.innertube.requests.markPlaybackFailure
import it.vfsfitvnm.innertube.requests.player
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

private data class CachedStreamUri(
    val uri: Uri,
    val expiresAtMillis: Long,
    val contentLength: Long?,
    val headers: Map<String, String>,
    val clientKey: String?,
    val isMuxed: Boolean = false
)

private data class ResolvedStreamUrl(
    val url: String,
    val expiresInSeconds: Long?,
    val contentLength: Long?,
    val headers: Map<String, String>,
    val clientKey: String?,
    val returnedVideoId: String? = null,
    val isMuxed: Boolean = false
)

private fun Throwable.hasHttpResponseCode(expectedCode: Int): Boolean {
    var current: Throwable? = this
    while (current != null) {
        if (current is InvalidResponseCodeException && current.responseCode == expectedCode) return true
        current = current.cause
    }
    return false
}

@Suppress("DEPRECATION")
class PlayerService : InvincibleService(), Player.Listener, PlaybackStatsListener.Callback,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private lateinit var mediaSession: MediaSession
    private val cache: SimpleCache by lazy { getCache(this) }
    private lateinit var player: ExoPlayer

    private val streamUrlCache = LinkedHashMap<String, CachedStreamUri>(64, 0.75f, true)
    private val liveDownloadProgress = ConcurrentHashMap<String, Pair<Long, Long>>()
    private val activePreloadJobs = ConcurrentHashMap<String, Job>()
    private val knownMediaItems = ConcurrentHashMap<String, MediaItem>()
    private val errorRecoveryAttempts = ConcurrentHashMap<String, Int>()
    private val streamResolveMutexes = ConcurrentHashMap<String, Mutex>()
    private var saveQueueJob: Job? = null
    private var autoRadioFallbackJob: Job? = null
    private var wasVideoModeActive = false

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
    private var radio: YouTubeRadio? = null
    private lateinit var bitmapProvider: BitmapProvider

    private val coroutineScope = CoroutineScope(Dispatchers.IO) + Job()

    private var sponsorBlockJob: Job? = null
    private var sponsorSegments: List<Segment> = emptyList()

    private fun startSponsorBlockForVideo(videoId: String) {
        sponsorBlockJob?.cancel()
        sponsorSegments = emptyList()
        sponsorBlockJob = coroutineScope.launch(Dispatchers.IO) {
            val segments = runCatching {
                SponsorBlock.segments(videoId).getOrNull()
            }.getOrNull().orEmpty()
                .filter { it.end > it.start }
                .sortedBy { it.start }

            sponsorSegments = segments
            if (segments.isEmpty()) return@launch

            val ctx = currentCoroutineContext()
            val lastSegmentEndMs = (segments.last().end * 1000f).toLong()

            while (ctx.isActive) {
                val waitMs = withContext(Dispatchers.Main) {
                    val posMs = player.currentPosition
                    if (!player.isPlaying || posMs >= lastSegmentEndMs) {
                        return@withContext 500L
                    }

                    val currentSec = posMs / 1000f
                    val activeSegment = segments.firstOrNull {
                        currentSec >= it.start && currentSec < it.end
                    }
                    if (activeSegment != null) {
                        val targetMs = (activeSegment.end * 1000f).toLong()
                        val duration = player.duration
                        val safeTarget = if (duration != C.TIME_UNSET) {
                            targetMs.coerceAtMost((duration - 150L).coerceAtLeast(0L))
                        } else {
                            targetMs
                        }
                        if (safeTarget > posMs) {
                            player.seekTo(safeTarget)
                        }
                        return@withContext 150L
                    }

                    val nextSegment = segments.firstOrNull { it.start > currentSec }
                        ?: return@withContext 500L

                    val speed = player.playbackParameters.speed.coerceAtLeast(0.25f)
                    (((nextSegment.start - currentSec) * 1000f) / speed)
                        .toLong()
                        .coerceIn(50L, 1000L)
                }

                delay(waitMs.milliseconds)
                yield()
            }
        }
    }

    private var volumeNormalizationJob: Job? = null

    private var isPersistentQueueEnabled = false
    private var isShowingThumbnailInLockscreen = false
    override var isInvincibilityEnabled = false

    private var audioManager: AudioManager? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val binder = Binder()
    private var isNotificationStarted = false

    override val notificationId: Int
        get() = NOTIFICATION_ID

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
            context = this,
            bitmapSize = (512 * resources.displayMetrics.density).roundToInt(),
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

        coroutineScope.launch(Dispatchers.IO) {
            cache
        }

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
            preferences.getBoolean(queueLoopEnabledKey, false) -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }

        player.skipSilenceEnabled = preferences.getBoolean(skipSilenceKey, false)
        player.addListener(this)
        player.addAnalyticsListener(PlaybackStatsListener(false, this))

        maybeRestorePlayerQueue()

        mediaSession = MediaSession(baseContext, "PlayerService").apply {
            setFlags(
                MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                        MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setCallback(SessionCallback(player))
            setPlaybackState(stateBuilder.build())
            setSessionActivity(
                activityPendingIntent<MainActivity>(flags = PendingIntent.FLAG_UPDATE_CURRENT) {
                    putExtra("expandPlayerBottomSheet", true)
                }
            )
            isActive = true
        }

        coroutineScope.launch {
            var first = true
            combine(mediaItemState, isLikedState) { mediaItem, _ ->
                if (first) {
                    first = false
                    return@combine
                }
                if (mediaItem == null) return@combine
                withContext(Dispatchers.Main) {
                    updatePlaybackState()
                    notification()?.let { notificationManager?.notify(NOTIFICATION_ID, it) }
                }
            }.collect()
        }

        notificationActionReceiver = NotificationActionReceiver(player)

        val filter = IntentFilter().apply {
            addAction(Action.play.value)
            addAction(Action.pause.value)
            addAction(Action.next.value)
            addAction(Action.previous.value)
            addAction(Action.shuffle.value)
            addAction(Action.like.value)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(notificationActionReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(notificationActionReceiver, filter)
        }

        maybeResumePlaybackWhenDeviceConnected()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        maybeSavePlayerQueue()
        if (!player.shouldBePlaying) {
            broadCastPendingIntent<NotificationDismissReceiver>().send()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        scheduleSavePlayerQueue()
    }

    override fun onDestroy() {
        runCatching {
            saveQueueJob?.cancel()
            autoRadioFallbackJob?.cancel()
            sponsorBlockJob?.cancel()
            volumeNormalizationJob?.cancel()
            binder.stopRadio()
            maybeSavePlayerQueue()

            preferences.unregisterOnSharedPreferenceChangeListener(this)

            audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
            audioDeviceCallback = null

            player.removeListener(this)
            player.stop()
            player.release()

            unregisterReceiver(notificationActionReceiver)

            mediaSession.isActive = false
            mediaSession.release()

            loudnessEnhancer?.release()
            loudnessEnhancer = null

            coroutineScope.cancel()
        }

        super.onDestroy()
    }

    override fun shouldBeInvincible(): Boolean {
        return !player.shouldBePlaying
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        handler.post {
            if (bitmapProvider.setDefaultBitmap() && player.currentMediaItem != null) {
                notification()?.let { notificationManager?.notify(NOTIFICATION_ID, it) }
            }
        }
        super.onConfigurationChanged(newConfig)
    }

    override fun onPlaybackStatsReady(
        eventTime: AnalyticsListener.EventTime,
        playbackStats: PlaybackStats
    ) {
        val windowCount = eventTime.timeline.windowCount
        if (windowCount <= 0 || eventTime.windowIndex !in 0 until windowCount) return

        val mediaItem =
            eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem

        val totalPlayTimeMs = playbackStats.totalPlayTimeMs

        mediaItem.mediaMetadata.extras?.let { extras ->
            val playlistBrowseId = extras.getString(playlistTasteSourceBrowseIdExtraKey)
            if (playlistBrowseId != null && totalPlayTimeMs > 5000) {
                val playTimeKey = playlistTastePlayTimePreferencePrefix + playlistBrowseId
                val songPlayTimeKey = playlistTasteSongPlayTimePreferencePrefix + mediaItem.mediaId
                val sourceName = extras.getString(playlistTasteSourceNameExtraKey)
                    ?.takeIf(String::isNotBlank)

                preferences.edit {
                    putLong(playTimeKey, preferences.getLong(playTimeKey, 0L) + totalPlayTimeMs)
                    putLong(
                        songPlayTimeKey,
                        preferences.getLong(songPlayTimeKey, 0L) + totalPlayTimeMs
                    )
                    sourceName?.let { name ->
                        putString(playlistTasteNamePreferencePrefix + playlistBrowseId, name)
                    }
                }
            }
        }

        if (mediaItem.mediaMetadata.extras?.getBoolean(isLocalMp3ExtraKey) == true) return

        if (totalPlayTimeMs > 1000) {
            query {
                Database.incrementTotalPlayTimeMs(mediaItem.mediaId, totalPlayTimeMs)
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
        mediaItem?.let { knownMediaItems[it.mediaId] = it }

        maybeRecoverPlaybackError()
        maybeNormalizeVolume()

        if (mediaItem == null) {
            sponsorBlockJob?.cancel()
            sponsorSegments = emptyList()
            bitmapProvider.listener?.invoke(null)
            return
        }

        if (mediaItem.mediaMetadata.artworkUri == bitmapProvider.lastUri) {
            bitmapProvider.listener?.invoke(bitmapProvider.lastBitmap)
        }

        val videoId = mediaItem.mediaId
        val isLocal = mediaItem.mediaMetadata.extras?.getBoolean(isLocalMp3ExtraKey) == true
        val hasExplicitVideoFlag =
            mediaItem.mediaMetadata.extras?.containsKey(isVideoPlaybackExtraKey) == true
        var isVideo = mediaItem.mediaMetadata.extras?.getBoolean(isVideoPlaybackExtraKey) == true

        // Only carry video mode onto new tracks that don't specify an explicit toggle choice
        val shouldCarryVideoMode = !isLocal && !isVideo && !hasExplicitVideoFlag &&
            wasVideoModeActive &&
            (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)

        if (shouldCarryVideoMode) {
            isVideo = true
            wasVideoModeActive = true
            val updatedExtras = Bundle(mediaItem.mediaMetadata.extras ?: Bundle()).apply {
                putBoolean(isVideoPlaybackExtraKey, true)
            }
            val updatedItem = mediaItem.buildUpon()
                .setCustomCacheKey("$videoId:video")
                .setMediaMetadata(
                    mediaItem.mediaMetadata.buildUpon().setExtras(updatedExtras).build()
                )
                .build()
            val currentIndex = player.currentMediaItemIndex
            if (currentIndex in 0 until player.mediaItemCount) {
                player.replaceMediaItem(currentIndex, updatedItem)
                return
            }
        }
        wasVideoModeActive = !isLocal && isVideo

        val targetVideoId = mediaItem.mediaMetadata.extras
            ?.getString("musicVideoId")
            ?.takeIf { it.isNotBlank() } ?: videoId

        if (!isLocal) {
            preloadFullSongToCache(
                videoId = videoId,
                targetVideoId = targetVideoId,
                isVideoPlayback = isVideo
            )
            startSponsorBlockForVideo(videoId)
        } else {
            sponsorBlockJob?.cancel()
            sponsorSegments = emptyList()
        }

        maybeProcessRadio()

        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
            updateMediaSessionQueue(player.currentTimeline)
        }
        scheduleSavePlayerQueue()
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        val window = Timeline.Window()
        if (knownMediaItems.size > 500) {
            knownMediaItems.clear()
        }
        for (i in 0 until timeline.windowCount) {
            val item = timeline.getWindow(i, window).mediaItem
            knownMediaItems[item.mediaId] = item
        }

        if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
            updateMediaSessionQueue(timeline)
        }
        scheduleSavePlayerQueue()
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        super.onPlaybackStateChanged(playbackState)

        if (playbackState == Player.STATE_READY && player.playWhenReady) {
            player.currentMediaItem?.mediaId?.let { id ->
                coroutineScope.launch(Dispatchers.Main) {
                    delay(1500.milliseconds)
                    if (player.playbackState == Player.STATE_READY &&
                        player.playWhenReady &&
                        player.currentMediaItem?.mediaId == id
                    ) {
                        errorRecoveryAttempts.remove(id)
                    }
                }
            }
        }
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        super.onRepeatModeChanged(repeatMode)

        val trackLoop = repeatMode == Player.REPEAT_MODE_ONE
        val queueLoop = repeatMode == Player.REPEAT_MODE_ALL

        if (preferences.getBoolean(trackLoopEnabledKey, false) != trackLoop ||
            preferences.getBoolean(queueLoopEnabledKey, false) != queueLoop
        ) {
            preferences.edit {
                putBoolean(trackLoopEnabledKey, trackLoop)
                putBoolean(queueLoopEnabledKey, queueLoop)
            }
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)

        val currentItem = player.currentMediaItem ?: return
        val mediaId = currentItem.mediaId
        if (currentItem.mediaMetadata.extras?.getBoolean(isLocalMp3ExtraKey) == true) return

        val attempt = (errorRecoveryAttempts[mediaId] ?: 0) + 1
        errorRecoveryAttempts[mediaId] = attempt

        val isVideo = currentItem.mediaMetadata.extras?.getBoolean(isVideoPlaybackExtraKey) == true
        val targetVideoId = currentItem.mediaMetadata.extras
            ?.getString("musicVideoId")
            ?.takeIf { it.isNotBlank() } ?: mediaId
        val streamCacheKey = if (isVideo) "$targetVideoId:video" else mediaId

        val (videoClient, audioClient) = synchronized(streamUrlCache) {
            val vc = if (isVideo) streamUrlCache.remove(streamCacheKey)?.clientKey else null
            val ac = streamUrlCache.remove(mediaId)?.clientKey
            vc to ac
        }

        val is403 = error.hasHttpResponseCode(403)
        val is410 = error.hasHttpResponseCode(410)
        val is416 = error.hasHttpResponseCode(416)

        if (is403 || is410) {
            if (videoClient != null) Innertube.markPlaybackFailure(targetVideoId, videoClient)
            else if (audioClient != null) Innertube.markPlaybackFailure(mediaId, audioClient)
        }

        if (is416 ||
            is403 ||
            is410 ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
            error.cause is EOFException ||
            attempt >= 2
        ) {
            activePreloadJobs.remove(streamCacheKey)?.cancel()
            liveDownloadProgress.remove(streamCacheKey)
            if (isVideo) {
                activePreloadJobs.remove(targetVideoId)?.cancel()
                liveDownloadProgress.remove(targetVideoId)
            }
            coroutineScope.launch(Dispatchers.IO) {
                runCatching { cache.removeResource(streamCacheKey) }
                if (isVideo) {
                    runCatching { cache.removeResource(targetVideoId) }
                }
            }
        }

        if (attempt <= 2) {
            player.prepare()
            player.play()
        } else {
            errorRecoveryAttempts.remove(mediaId)
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            }
        }
    }

    private fun updateMediaSessionQueue(timeline: Timeline) {
        if (timeline.windowCount <= 0) {
            mediaSession.setQueue(emptyList())
            return
        }

        val builder = MediaDescription.Builder()

        val currentMediaItemIndex = player.currentMediaItemIndex.coerceIn(0, timeline.windowCount - 1)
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
        if (player.repeatMode != Player.REPEAT_MODE_OFF) return
        if (binder.isRadioActiveOrLoading()) return

        val currentItem = player.currentMediaItem ?: return
        if (currentItem.mediaMetadata.extras?.getBoolean(isLocalMp3ExtraKey) == true) return

        val remainingUpcoming = player.mediaItemCount - player.currentMediaItemIndex
        if (remainingUpcoming > 3 || player.mediaItemCount >= MAX_RADIO_QUEUE_SIZE) return

        if (radio != null) {
            binder.setLoadingRadio(true)
            coroutineScope.launch(Dispatchers.Main) {
                try {
                    val newItems = withContext(Dispatchers.IO) {
                        runCatching { radio?.process() }.getOrDefault(emptyList())
                    }.orEmpty()
                    if (newItems.isNotEmpty()) {
                        val existingIds = player.currentTimeline.mediaItems.map { it.mediaId }.toHashSet()
                        val uniqueItems = newItems.filter { existingIds.add(it.mediaId) }
                        if (uniqueItems.isNotEmpty()) {
                            val slots = (MAX_RADIO_QUEUE_SIZE - player.mediaItemCount).coerceAtLeast(0)
                            if (slots > 0) {
                                player.addMediaItems(uniqueItems.take(slots))
                            }
                        }
                    }
                } finally {
                    binder.setLoadingRadio(false)
                }
            }
        } else {
            val mediaId = currentItem.mediaId
            if (mediaId.isNotBlank()) {
                binder.setupRadio(NavigationEndpoint.Endpoint.Watch(videoId = mediaId))
            }
        }
    }

    private fun scheduleSavePlayerQueue() {
        if (!isPersistentQueueEnabled) return
        saveQueueJob?.cancel()
        saveQueueJob = coroutineScope.launch(Dispatchers.Main) {
            delay(1500.milliseconds)
            maybeSavePlayerQueue()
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
            transaction {
                runCatching {
                    Database.clearQueue()
                    if (queuedMediaItems.isNotEmpty()) {
                        Database.insert(queuedMediaItems)
                    }
                }
            }
        }
    }

    private fun maybeRestorePlayerQueue() {
        if (!isPersistentQueueEnabled) return

        transaction {
            val queuedSong = Database.queue()
            if (queuedSong.isEmpty()) return@transaction
            Database.clearQueue()

            val index = queuedSong.indexOfFirst { it.position != null }.coerceAtLeast(0)

            handler.post {
                runCatching {
                    if (player.mediaItemCount > 0) return@runCatching

                    player.setMediaItems(
                        queuedSong.map { queuedItem ->
                            val existingExtras = queuedItem.mediaItem.mediaMetadata.extras
                            val isLocal = existingExtras?.getBoolean(isLocalMp3ExtraKey) == true
                            val isVideo = existingExtras?.getBoolean(isVideoPlaybackExtraKey) == true
                            val targetVideoId = existingExtras?.getString("musicVideoId")?.takeIf { it.isNotBlank() } ?: queuedItem.mediaItem.mediaId
                            val updatedExtras = (existingExtras?.let(::Bundle) ?: Bundle()).apply {
                                putBoolean("isFromPersistentQueue", true)
                            }
                            val builder = queuedItem.mediaItem.buildUpon()
                            if (!isLocal) {
                                builder.setUri(queuedItem.mediaItem.mediaId)
                                    .setCustomCacheKey(if (isVideo) "$targetVideoId:video" else queuedItem.mediaItem.mediaId)
                            }
                            builder.setMediaMetadata(
                                queuedItem.mediaItem.mediaMetadata.buildUpon()
                                    .setExtras(updatedExtras)
                                    .build()
                            ).build()
                        },
                        index,
                        queuedSong[index].position ?: C.TIME_UNSET
                    )
                    player.prepare()

                    isNotificationStarted = true
                    runCatching { startForegroundService(this@PlayerService, intent<PlayerService>()) }
                    notification()?.let { startForeground(NOTIFICATION_ID, it) }
                }
            }
        }
    }

    private fun maybeNormalizeVolume() {
        if (!preferences.getBoolean(volumeNormalizationKey, false)) {
            runCatching {
                loudnessEnhancer?.enabled = false
                loudnessEnhancer?.release()
            }
            loudnessEnhancer = null
            volumeNormalizationJob?.cancel()
            volumeNormalizationJob = null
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
                    runCatching {
                        val rawGainMb = -((loudnessDb ?: 0f) * 100f).roundToInt() + 500
                        val clampedGainMb = rawGainMb.coerceIn(-2000, 2000)
                        loudnessEnhancer?.setTargetGain(clampedGainMb)
                        loudnessEnhancer?.enabled = true
                    }
                }
            }
        }
    }

    private fun maybeShowSongCoverInLockScreen() = handler.post {
        val bitmap =
            if (isAtLeastAndroid13 || isShowingThumbnailInLockscreen) bitmapProvider.bitmap else null
        val artworkUriString = player.mediaMetadata.artworkUri?.toString()?.thumbnail(512)

        metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, bitmap)
        metadataBuilder.putString(MediaMetadata.METADATA_KEY_ART_URI, artworkUriString)

        metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bitmap)
        metadataBuilder.putString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI, artworkUriString)

        if (isAtLeastAndroid13 && player.currentMediaItemIndex == 0) {
            metadataBuilder.putText(
                MediaMetadata.METADATA_KEY_TITLE,
                "${player.mediaMetadata.title?.toString().orEmpty()} "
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

            if (audioDeviceCallback == null) {
                audioDeviceCallback = object : AudioDeviceCallback() {
                    private fun canPlayMusic(audioDeviceInfo: AudioDeviceInfo): Boolean {
                        return audioDeviceInfo.isSink && (
                                audioDeviceInfo.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                                        audioDeviceInfo.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                                        audioDeviceInfo.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                                        (isAtLeastAndroid8 && audioDeviceInfo.type == AudioDeviceInfo.TYPE_USB_HEADSET)
                                )
                    }

                    override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) {
                        if (!player.isPlaying && addedDevices.any(::canPlayMusic)) {
                            player.play()
                        }
                    }

                    override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) = Unit
                }
                audioManager?.registerAudioDeviceCallback(audioDeviceCallback, handler)
            }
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
                        .setActiveQueueItemId(player.currentMediaItemIndex.toLong())
                        .setState(
                            player.androidPlaybackState,
                            player.currentPosition,
                            player.playbackParameters.speed,
                            SystemClock.elapsedRealtime()
                        )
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
            val artworkUriString = player.mediaMetadata.artworkUri?.toString()?.thumbnail(512)
            mediaSession.setMetadata(
                metadataBuilder
                    .putText(MediaMetadata.METADATA_KEY_TITLE, player.mediaMetadata.title?.toString().orEmpty())
                    .putText(MediaMetadata.METADATA_KEY_ARTIST, player.mediaMetadata.artist?.toString().orEmpty())
                    .putText(MediaMetadata.METADATA_KEY_ALBUM, player.mediaMetadata.albumTitle?.toString().orEmpty())
                    .putString(MediaMetadata.METADATA_KEY_ART_URI, artworkUriString)
                    .putString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI, artworkUriString)
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, player.duration)
                    .build()
            )
        }

        updatePlaybackState()

        if (!events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_MEDIA_METADATA_CHANGED
            )
        ) {
            return
        }

        val notification = notification()

        if (notification == null) {
            if (isNotificationStarted) {
                isNotificationStarted = false
                makeInvincible(false)
                stopForeground(STOP_FOREGROUND_DETACH)
                sendCloseEqualizerIntent()
            }
            notificationManager?.cancel(NOTIFICATION_ID)
            return
        }

        if (player.shouldBePlaying && !isNotificationStarted) {
            isNotificationStarted = true
            runCatching { startForegroundService(this@PlayerService, intent<PlayerService>()) }
            startForeground(NOTIFICATION_ID, notification)
            makeInvincible(false)
            sendOpenEqualizerIntent()
        } else {
            if (!player.shouldBePlaying && isNotificationStarted) {
                isNotificationStarted = false
                stopForeground(STOP_FOREGROUND_DETACH)
                makeInvincible(true)
                sendCloseEqualizerIntent()
            }
            notificationManager?.notify(NOTIFICATION_ID, notification)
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
                    isShowingThumbnailInLockscreen = sharedPreferences.getBoolean(key, false)
                }
                maybeShowSongCoverInLockScreen()
            }

            audioQualityKey -> {
                synchronized(streamUrlCache) {
                    streamUrlCache.clear()
                }
                val currentMediaItem = player.currentMediaItem
                if (currentMediaItem != null && player.isPlaying) {
                    val pos = player.currentPosition
                    val items = player.currentTimeline.mediaItems
                    val index = player.currentMediaItemIndex
                    player.setMediaItems(items, index, pos)
                    player.prepare()
                    player.play()
                }
            }

            trackLoopEnabledKey, queueLoopEnabledKey -> {
                player.repeatMode = when {
                    preferences.getBoolean(trackLoopEnabledKey, false) -> Player.REPEAT_MODE_ONE
                    preferences.getBoolean(queueLoopEnabledKey, false) -> Player.REPEAT_MODE_ALL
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

    private fun likeAction() = mediaItemState.value?.let { mediaItem ->
        transaction {
            Database.like(
                mediaItem.mediaId,
                if (isLikedState.value) null else System.currentTimeMillis()
            )
        }
    }.let { }

    override fun notification(): Notification? {
        if (player.currentMediaItem == null) return null

        val playIntent = Action.play.pendingIntent
        val pauseIntent = Action.pause.pendingIntent
        val nextIntent = Action.next.pendingIntent
        val prevIntent = Action.previous.pendingIntent
        val shuffleIntent = Action.shuffle.pendingIntent
        val likeIntent = Action.like.pendingIntent

        val mediaMetadata = player.mediaMetadata

        val builder = if (isAtLeastAndroid8) {
            Notification.Builder(applicationContext, NOTIFICATION_CHANNEL_ID)
        } else {
            Notification.Builder(applicationContext)
        }
            .setContentTitle(mediaMetadata.title?.toString().orEmpty())
            .setContentText(mediaMetadata.artist?.toString().orEmpty())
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
                if (isLikedState.value) R.drawable.heart else R.drawable.heart_outline,
                "Like",
                likeIntent
            )
            .addAction(
                if (player.shuffleModeEnabled) R.drawable.shuffle else R.drawable.shuffle_off,
                if (player.shuffleModeEnabled) "Shuffle on" else "Shuffle off",
                shuffleIntent
            )

        bitmapProvider.load(mediaMetadata.artworkUri) { bitmap ->
            maybeShowSongCoverInLockScreen()
            if (player.currentMediaItem != null) {
                notificationManager?.notify(NOTIFICATION_ID, builder.setLargeIcon(bitmap).build())
            }
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        notificationManager = getSystemService()

        if (!isAtLeastAndroid8) return

        notificationManager?.run {
            if (getNotificationChannel(NOTIFICATION_CHANNEL_ID) == null) {
                createNotificationChannel(
                    NotificationChannel(
                        NOTIFICATION_CHANNEL_ID,
                        "Now playing",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        setSound(null, null)
                        enableLights(false)
                        enableVibration(false)
                    }
                )
            }

            if (getNotificationChannel(SLEEP_TIMER_NOTIFICATION_CHANNEL_ID) == null) {
                createNotificationChannel(
                    NotificationChannel(
                        SLEEP_TIMER_NOTIFICATION_CHANNEL_ID,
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

    @androidx.media3.common.util.UnstableApi
    private class VerifyingCacheDataSource(
        private val delegate: DataSource,
        private val onCorruptedCache: (key: String) -> Unit
    ) : DataSource by delegate {
        private var currentKey: String? = null

        override fun getResponseHeaders(): Map<String, List<String>> = delegate.responseHeaders

        override fun open(dataSpec: DataSpec): Long {
            currentKey = dataSpec.key
            return try {
                delegate.open(dataSpec)
            } catch (error: IOException) {
                if (error !is InterruptedIOException) {
                    currentKey?.let(onCorruptedCache)
                }
                throw error
            }
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            return try {
                delegate.read(buffer, offset, length)
            } catch (error: IOException) {
                if (error !is InterruptedIOException) {
                    currentKey?.let(onCorruptedCache)
                }
                throw error
            }
        }
    }

    @androidx.media3.common.util.UnstableApi
    private fun createBaseCacheDataSource(): CacheDataSource.Factory {
        val cacheSinkFactory = CacheDataSink.Factory()
            .setCache(cache)
            .setFragmentSize(2L * 1024L * 1024L)

        return CacheDataSource.Factory()
            .setCache(cache)
            .setCacheWriteDataSinkFactory(cacheSinkFactory)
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

    @androidx.media3.common.util.UnstableApi
    private fun createCacheDataSource(): DataSource.Factory {
        val baseFactory = createBaseCacheDataSource()
        return DataSource.Factory {
            VerifyingCacheDataSource(
                delegate = baseFactory.createDataSource(),
                onCorruptedCache = { key ->
                    liveDownloadProgress.remove(key)
                    runCatching { cache.removeResource(key) }.getOrNull()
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
        clientKey: String?,
        isMuxed: Boolean = false
    ) = synchronized(streamUrlCache) {
        val now = System.currentTimeMillis()
        val expirySeconds = uri.getQueryParameter("expire")?.toLongOrNull()
        val expiry = expirySeconds?.let { it * 1000L - 30_000L }
            ?: expiresInSeconds?.let { now + it * 1000L - 30_000L }
            ?: (now + 3 * 60_000L)
        streamUrlCache[videoId] = CachedStreamUri(uri, expiry, contentLength, headers, clientKey, isMuxed)
        while (streamUrlCache.size > 64) {
            streamUrlCache.entries.iterator().run {
                if (hasNext()) {
                    @Suppress("UNUSED_EXPRESSION")
                    next()
                    remove()
                }
            }
        }
    }

    private fun preloadFullSongToCache(
        videoId: String,
        targetVideoId: String = videoId,
        isVideoPlayback: Boolean
    ) {
        if (isVideoPlayback) {
            coroutineScope.launch(Dispatchers.IO) {
                ensureStreamUrlCached(
                    videoId = targetVideoId,
                    isVideoPlayback = true,
                    allowVideoOnly = targetVideoId != videoId
                )
            }
        }

        val audioCacheKey = videoId
        if (activePreloadJobs[audioCacheKey]?.isActive == true) return

        val job = coroutineScope.launch(Dispatchers.IO) {
            try {
                val cachedStream = ensureStreamUrlCached(videoId, isVideoPlayback = false) ?: return@launch
                val metadataLength = ContentMetadata
                    .getContentLength(cache.getContentMetadata(audioCacheKey))
                    .takeIf { it != C.LENGTH_UNSET.toLong() && it > 0L }
                val knownLength = cachedStream.contentLength?.takeIf { it > 0L } ?: metadataLength

                if (knownLength != null && cache.isCached(audioCacheKey, 0, knownLength)) {
                    liveDownloadProgress[audioCacheKey] = knownLength to knownLength
                    return@launch
                }

                var updatedDbLength = knownLength != null

                runCatching {
                    val cacheDataSource = createBaseCacheDataSource().createDataSource()
                    val dataSpec = DataSpec.Builder()
                        .setUri(cachedStream.uri)
                        .setKey(audioCacheKey)
                        .setHttpRequestHeaders(cachedStream.headers)
                        .build()

                    val cacheWriter = CacheWriter(
                        cacheDataSource,
                        dataSpec,
                        null
                    ) { requestLength, bytesCached, _ ->
                        val resolvedTotal = if (requestLength > 0L) requestLength else (knownLength ?: 0L)
                        liveDownloadProgress[audioCacheKey] = bytesCached to resolvedTotal

                        if (!updatedDbLength && requestLength > 0L) {
                            updatedDbLength = true
                            coroutineScope.launch(Dispatchers.IO) {
                                val existing = runCatching { Database.format(videoId).firstOrNull() }.getOrNull()
                                if (existing != null && (existing.contentLength ?: 0L) <= 0L) {
                                    transaction {
                                        runCatching {
                                            Database.insert(existing.copy(contentLength = requestLength))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    cacheWriter.cache()
                }.getOrNull()
            } finally {
                activePreloadJobs.remove(audioCacheKey)
            }
        }
        activePreloadJobs[audioCacheKey] = job
    }

    private fun isNetworkSlowOrPoor(): Boolean {
        val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val activeNetwork = connectivityManager.activeNetwork ?: return true
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return true
        val isMetered = !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val hasCellular = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val downlinkKbps = capabilities.linkDownstreamBandwidthKbps
        return isMetered || hasCellular || (downlinkKbps in 1..800)
    }

    private suspend fun ensureStreamUrlCached(
        videoId: String,
        isVideoPlayback: Boolean,
        allowVideoOnly: Boolean = false
    ): CachedStreamUri? {
        val streamCacheKey = if (isVideoPlayback) "$videoId:video" else videoId
        val mutex = streamResolveMutexes[streamCacheKey]
            ?: Mutex().let { created ->
                streamResolveMutexes.putIfAbsent(streamCacheKey, created) ?: created
            }

        return mutex.withLock {
            if (!isVideoPlayback) {
                val permanentFile = filesDir.resolve("downloads/$videoId.cache")
                if (permanentFile.exists() && permanentFile.length() > 0L) {
                    val cachedUri = CachedStreamUri(
                        uri = permanentFile.toUri(),
                        expiresAtMillis = Long.MAX_VALUE,
                        contentLength = permanentFile.length(),
                        headers = emptyMap(),
                        clientKey = "permanent"
                    )
                    synchronized(streamUrlCache) {
                        streamUrlCache[streamCacheKey] = cachedUri
                    }
                    return@withLock cachedUri
                }
            }

            val audioQuality = preferences.getEnum(audioQualityKey, AudioQuality.Auto)
            val isLowQualityPreferred = audioQuality == AudioQuality.Low ||
                (audioQuality == AudioQuality.Auto && isNetworkSlowOrPoor())

            if (!isLowQualityPreferred && !isVideoPlayback) {
                val format = runCatching { Database.format(videoId).firstOrNull() }.getOrNull()
                if (format != null && (format.bitrate ?: 0L) <= 80_000L) {
                    runCatching { cache.removeResource(streamCacheKey) }.getOrNull()
                    synchronized(streamUrlCache) { streamUrlCache.remove(streamCacheKey) }
                }
            }

            cachedStreamUri(streamCacheKey)?.let { cachedVideo ->
                if (!isVideoPlayback || allowVideoOnly || cachedVideo.isMuxed ||
                    cachedStreamUri(videoId) != null ||
                    filesDir.resolve("downloads/$videoId.cache").let { it.exists() && it.length() > 0L }
                ) {
                    return@withLock cachedVideo
                }
            }

            val mediaItem = knownMediaItems[videoId] ?: withContext(Dispatchers.Main) {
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

            fun selectAudioFormat(streamingData: PlayerResponse.StreamingData?): PlayerResponse.StreamingData.AdaptiveFormat? {
                val combined = streamingData?.adaptiveFormats.orEmpty() + streamingData?.formats.orEmpty()
                val audioFormats = combined.filter { !it.url.isNullOrBlank() && it.mimeType.startsWith("audio/") }
                return if (isLowQualityPreferred) {
                    audioFormats.filter { (it.bitrate ?: 0L) <= 80_000L }.maxByOrNull { it.bitrate ?: 0L }
                        ?: audioFormats.minByOrNull { it.bitrate ?: Long.MAX_VALUE }
                        ?: streamingData?.highestQualityFormat
                } else {
                    streamingData?.highestQualityFormat
                        ?: audioFormats.maxByOrNull { it.bitrate ?: 0L }
                }
            }

            fun hasPlayableVideo(body: PlayerResponse?): Boolean {
                if (body?.playabilityStatus?.status != "OK") return false
                val sd = body.streamingData ?: return false
                val adaptiveUrlOk = !sd.bestAdaptiveVideoFormat?.url.isNullOrBlank()
                val audioUrlOk = !selectAudioFormat(sd)?.url.isNullOrBlank()
                val muxedUrlOk = !sd.highestQualityMuxedVideoFormat?.url.isNullOrBlank()
                return (adaptiveUrlOk && (audioUrlOk || allowVideoOnly)) || muxedUrlOk
            }

            fun persistFormatMetadata(
                fmt: PlayerResponse.StreamingData.AdaptiveFormat,
                body: PlayerResponse
            ) {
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

                val resolvedContentLength = fmt.contentLength?.takeIf { it > 0L }
                    ?: ContentMetadata
                        .getContentLength(cache.getContentMetadata(videoId))
                        .takeIf { it != C.LENGTH_UNSET.toLong() && it > 0L }

                transaction {
                    runCatching {
                        mediaItem?.let(Database::insert)

                        Database.insert(
                            Format(
                                songId = videoId,
                                itag = fmt.itag,
                                mimeType = fmt.mimeType,
                                bitrate = fmt.bitrate,
                                loudnessDb = body.effectiveLoudnessDb
                                    ?: body.playerConfig?.audioConfig?.normalizedLoudnessDb,
                                contentLength = resolvedContentLength,
                                lastModified = fmt.lastModified
                            )
                        )
                    }
                }
            }

            var urlResult = Innertube.player(
                body = playerBody,
                clientOverride = clientOverride,
                preferVideo = isVideoPlayback
            )

            // Retry with Auto client if the overridden client returned no playable video URL
            if (isVideoPlayback && clientOverride != null && !hasPlayableVideo(urlResult?.getOrNull())) {
                Log.w(
                    TAG,
                    "Video resolve failed on client=$playbackClient for $videoId " +
                        "(status=${urlResult?.getOrNull()?.playabilityStatus?.status}); retrying Auto"
                )
                urlResult = Innertube.player(
                    body = playerBody,
                    clientOverride = null,
                    preferVideo = true
                )
            }

            if (isVideoPlayback) {
                val body = urlResult?.getOrNull() ?: run {
                    Log.w(TAG, "Video resolve returned null body for $videoId")
                    return@withLock null
                }
                if (body.playabilityStatus?.status != "OK") {
                    Log.w(
                        TAG,
                        "Video resolve status=${body.playabilityStatus?.status} " +
                            "client=${body.clientKey} for $videoId"
                    )
                    return@withLock null
                }

                val adaptiveVideo = body.streamingData?.bestAdaptiveVideoFormat
                val adaptiveVideoUrl = adaptiveVideo?.url?.takeIf { it.isNotBlank() }
                val audioFormat = selectAudioFormat(body.streamingData)
                val audioFormatUrl = audioFormat?.url?.takeIf { it.isNotBlank() }
                val muxedVideo = body.streamingData?.highestQualityMuxedVideoFormat
                val muxedVideoUrl = muxedVideo?.url?.takeIf { it.isNotBlank() }

                return@withLock when {
                    adaptiveVideoUrl != null && (audioFormatUrl != null || allowVideoOnly) -> {
                        if (audioFormat != null && audioFormatUrl != null) {
                            persistFormatMetadata(audioFormat, body)
                            val audioUri = audioFormatUrl.toUri()
                            cacheStreamUri(
                                videoId = videoId,
                                uri = audioUri,
                                expiresInSeconds = body.streamingData?.expiresInSeconds,
                                contentLength = audioFormat.contentLength,
                                headers = body.streamHeaders,
                                clientKey = body.clientKey,
                                isMuxed = false
                            )
                            body.videoDetails?.videoId?.takeIf { it != videoId }?.let { returnedId ->
                                cacheStreamUri(
                                    videoId = returnedId,
                                    uri = audioUri,
                                    expiresInSeconds = body.streamingData?.expiresInSeconds,
                                    contentLength = audioFormat.contentLength,
                                    headers = body.streamHeaders,
                                    clientKey = body.clientKey,
                                    isMuxed = false
                                )
                            }
                        }

                        val videoUri = adaptiveVideoUrl.toUri()
                        cacheStreamUri(
                            videoId = streamCacheKey,
                            uri = videoUri,
                            expiresInSeconds = body.streamingData?.expiresInSeconds,
                            contentLength = adaptiveVideo.contentLength,
                            headers = body.streamHeaders,
                            clientKey = body.clientKey,
                            isMuxed = false
                        )
                        body.videoDetails?.videoId?.takeIf { it != videoId }?.let { returnedId ->
                            cacheStreamUri(
                                videoId = "$returnedId:video",
                                uri = videoUri,
                                expiresInSeconds = body.streamingData?.expiresInSeconds,
                                contentLength = adaptiveVideo.contentLength,
                                headers = body.streamHeaders,
                                clientKey = body.clientKey,
                                isMuxed = false
                            )
                        }
                        Log.d(
                            TAG,
                            "Resolved adaptive video for $videoId (itag=${adaptiveVideo.itag}, client=${body.clientKey})"
                        )
                        cachedStreamUri(streamCacheKey)
                    }

                    muxedVideoUrl != null -> {
                        cacheStreamUri(
                            videoId = streamCacheKey,
                            uri = muxedVideoUrl.toUri(),
                            expiresInSeconds = body.streamingData?.expiresInSeconds,
                            contentLength = muxedVideo.contentLength,
                            headers = body.streamHeaders,
                            clientKey = body.clientKey,
                            isMuxed = true
                        )
                        Log.d(
                            TAG,
                            "Resolved muxed video for $videoId (itag=${muxedVideo.itag}, client=${body.clientKey})"
                        )
                        cachedStreamUri(streamCacheKey)
                    }

                    audioFormat != null && audioFormatUrl != null -> {
                        persistFormatMetadata(audioFormat, body)
                        cacheStreamUri(
                            videoId = videoId,
                            uri = audioFormatUrl.toUri(),
                            expiresInSeconds = body.streamingData?.expiresInSeconds,
                            contentLength = audioFormat.contentLength,
                            headers = body.streamHeaders,
                            clientKey = body.clientKey,
                            isMuxed = false
                        )
                        Log.w(
                            TAG,
                            "No playable video URL for $videoId (client=${body.clientKey}, " +
                                "adaptiveUrlNull=${adaptiveVideo != null && adaptiveVideoUrl == null}, " +
                                "muxedUrlNull=${muxedVideo != null && muxedVideoUrl == null})"
                        )
                        null
                    }

                    else -> {
                        Log.w(TAG, "No playable video or audio URL for $videoId (client=${body.clientKey})")
                        null
                    }
                }
            }

            val resolvedStream = urlResult?.mapCatching { body ->
                when (val status = body.playabilityStatus?.status) {
                    "OK" -> {
                        val format = selectAudioFormat(body.streamingData)
                        format?.let { fmt ->
                            persistFormatMetadata(fmt, body)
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
            }?.getOrNull() ?: return@withLock null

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
                    videoId = returnedId,
                    uri = uri,
                    expiresInSeconds = resolvedStream.expiresInSeconds,
                    contentLength = resolvedStream.contentLength,
                    headers = resolvedStream.headers,
                    clientKey = resolvedStream.clientKey
                )
            }
            cachedStreamUri(streamCacheKey)
        }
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

            val boundedLength = if (spec.length != C.LENGTH_UNSET.toLong() && spec.length > 0L) {
                minOf(spec.length, remaining)
            } else {
                remaining
            }
            return spec.subrange(0, boundedLength)
        }

        return ResolvingDataSource.Factory(createCacheDataSource()) { dataSpec ->
            if (dataSpec.uri.scheme == "content" || dataSpec.uri.scheme == "file") {
                return@Factory dataSpec
            }

            val streamCacheKey = dataSpec.key ?: error("A key must be set")
            val isVideoStream = streamCacheKey.endsWith(":video")
            val videoId = streamCacheKey.removeSuffix(":video")

            val metadataLength = ContentMetadata
                .getContentLength(cache.getContentMetadata(streamCacheKey))
                .takeIf { it != C.LENGTH_UNSET.toLong() && it > 0L }
            val knownTotalLength = metadataLength ?: if (!isVideoStream) {
                runCatching {
                    runBlocking(Dispatchers.IO) {
                        Database.format(videoId).firstOrNull()?.contentLength
                    }
                }.getOrNull()?.takeIf { it > 0L }
            } else {
                null
            }

            val isRangeCached = if (dataSpec.length != C.LENGTH_UNSET.toLong() && dataSpec.length > 0L) {
                cache.isCached(streamCacheKey, dataSpec.position, dataSpec.length)
            } else {
                knownTotalLength != null &&
                        dataSpec.position < knownTotalLength &&
                        cache.isCached(streamCacheKey, dataSpec.position, knownTotalLength - dataSpec.position)
            }

            if (isRangeCached) {
                val dummyUri = "https://music.youtube.com/watch?v=$videoId".toUri()
                return@Factory dataSpec.buildUpon()
                    .setUri(dummyUri)
                    .setKey(streamCacheKey)
                    .build()
            }

            val attempts = synchronized(cacheRetryMap) { cacheRetryMap[streamCacheKey] ?: 0 }

            var cachedStream = cachedStreamUri(streamCacheKey)
            if (cachedStream == null) {
                cachedStream = runBlocking(Dispatchers.IO) {
                    runCatching { ensureStreamUrlCached(videoId, isVideoStream) }.getOrNull()
                }
            }

            if (cachedStream != null) {
                synchronized(cacheRetryMap) { cacheRetryMap.remove(streamCacheKey) }
                dataSpec.buildUpon()
                    .setUri(cachedStream.uri)
                    .setKey(streamCacheKey)
                    .build()
                    .ranged(cachedStream.contentLength, cachedStream.headers)
            } else if (attempts < 2) {
                synchronized(cacheRetryMap) { cacheRetryMap[streamCacheKey] = attempts + 1 }
                runCatching { cache.removeResource(streamCacheKey) }.getOrNull()
                synchronized(streamUrlCache) { streamUrlCache.remove(streamCacheKey) }

                val retryStream = runBlocking(Dispatchers.IO) {
                    runCatching { ensureStreamUrlCached(videoId, isVideoStream) }.getOrNull()
                }

                if (retryStream != null) {
                    dataSpec.buildUpon()
                        .setUri(retryStream.uri)
                        .setKey(streamCacheKey)
                        .build()
                        .ranged(retryStream.contentLength, retryStream.headers)
                } else {
                    throw IOException("Failed to resolve stream URL for $videoId")
                }
            } else {
                synchronized(cacheRetryMap) { cacheRetryMap.remove(streamCacheKey) }
                throw PlaybackException(
                    "Playback failed after cache verifier retries",
                    null,
                    PlaybackException.ERROR_CODE_REMOTE_ERROR
                )
            }
        }
    }

    @androidx.media3.common.util.UnstableApi
    private inner class VideoAwareMediaSource(
        private val sourceMediaItem: MediaItem,
        private val defaultFactory: DefaultMediaSourceFactory
    ) : CompositeMediaSource<Int>() {
        private var childSource: MediaSource? = null
        private var resolveJob: Job? = null
        private val prepareGeneration = AtomicInteger(0)

        override fun getMediaItem(): MediaItem = sourceMediaItem

        override fun prepareSourceInternal(mediaTransferListener: TransferListener?) {
            super.prepareSourceInternal(mediaTransferListener)
            val generation = prepareGeneration.incrementAndGet()
            val audioId = sourceMediaItem.mediaId
            val targetVideoId = sourceMediaItem.mediaMetadata.extras
                ?.getString("musicVideoId")
                ?.takeIf { it.isNotBlank() } ?: audioId
            val videoCacheKey = "$targetVideoId:video"
            val isSeparateVideo = targetVideoId != audioId
            val playbackHandler = Util.createHandlerForCurrentLooper()

            fun buildChildSource(videoStream: CachedStreamUri?): MediaSource {
                val videoItem = sourceMediaItem.buildUpon()
                    .setUri(targetVideoId)
                    .setMimeType(null)
                    .setCustomCacheKey(videoCacheKey)
                    .build()
                val audioItem = sourceMediaItem.buildUpon()
                    .setUri(audioId)
                    .setCustomCacheKey(audioId)
                    .build()

                return when {
                    videoStream != null && !videoStream.isMuxed -> {
                        Log.d(TAG, "VideoAwareMediaSource: MergingMediaSource audio=$audioId video=$targetVideoId")
                        MergingMediaSource(
                            /* adjustPeriodTimeOffsets = */ true,
                            /* clipDurations = */ true,
                            defaultFactory.createMediaSource(videoItem),
                            defaultFactory.createMediaSource(audioItem)
                        )
                    }
                    videoStream != null && videoStream.isMuxed -> {
                        Log.d(TAG, "VideoAwareMediaSource: muxed video=$targetVideoId")
                        defaultFactory.createMediaSource(videoItem)
                    }
                    else -> {
                        Log.w(TAG, "VideoAwareMediaSource: falling back to audio-only for audio=$audioId video=$targetVideoId")
                        defaultFactory.createMediaSource(audioItem)
                    }
                }
            }

            val hasAudioForMerge = cachedStreamUri(audioId) != null ||
                filesDir.resolve("downloads/$audioId.cache").let { it.exists() && it.length() > 0L }
            val cachedVideo = cachedStreamUri(videoCacheKey)
            if (cachedVideo != null && (cachedVideo.isMuxed || hasAudioForMerge)) {
                val resolved = buildChildSource(cachedVideo)
                childSource = resolved
                prepareChildSource(0, resolved)
                return
            }

            resolveJob = coroutineScope.launch(Dispatchers.IO) {
                val videoStream = try {
                    ensureStreamUrlCached(
                        videoId = targetVideoId,
                        isVideoPlayback = true,
                        allowVideoOnly = isSeparateVideo
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.w(TAG, "VideoAwareMediaSource resolve threw for $targetVideoId", t)
                    null
                }

                playbackHandler.post {
                    if (generation != prepareGeneration.get()) return@post
                    val resolved = buildChildSource(videoStream)
                    childSource = resolved
                    prepareChildSource(0, resolved)
                }
            }
        }

        override fun onChildSourceInfoRefreshed(
            childSourceId: Int,
            mediaSource: MediaSource,
            newTimeline: Timeline
        ) {
            refreshSourceInfo(newTimeline)
        }

        override fun createPeriod(
            id: MediaSource.MediaPeriodId,
            allocator: Allocator,
            startPositionUs: Long
        ): MediaPeriod {
            return childSource?.createPeriod(id, allocator, startPositionUs)
                ?: error("Child MediaSource not prepared")
        }

        override fun releasePeriod(mediaPeriod: MediaPeriod) {
            childSource?.releasePeriod(mediaPeriod)
        }

        override fun releaseSourceInternal() {
            prepareGeneration.incrementAndGet()
            resolveJob?.cancel()
            resolveJob = null
            super.releaseSourceInternal()
            childSource = null
        }
    }

    @androidx.media3.common.util.UnstableApi
    private fun createMediaSourceFactory(): MediaSource.Factory {
        val defaultFactory = DefaultMediaSourceFactory(createDataSourceFactory(), createExtractorsFactory())
        return object : MediaSource.Factory {
            override fun setDrmSessionManagerProvider(
                drmSessionManagerProvider: DrmSessionManagerProvider
            ): MediaSource.Factory {
                defaultFactory.setDrmSessionManagerProvider(drmSessionManagerProvider)
                return this
            }

            override fun setLoadErrorHandlingPolicy(
                loadErrorHandlingPolicy: LoadErrorHandlingPolicy
            ): MediaSource.Factory {
                defaultFactory.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
                return this
            }

            override fun getSupportedTypes(): IntArray = defaultFactory.supportedTypes

            override fun createMediaSource(mediaItem: MediaItem): MediaSource {
                val isLocal = mediaItem.mediaMetadata.extras?.getBoolean(isLocalMp3ExtraKey) == true
                val isVideoPlayback = !isLocal &&
                    mediaItem.mediaMetadata.extras?.getBoolean(isVideoPlaybackExtraKey) == true
                return if (isVideoPlayback) {
                    VideoAwareMediaSource(mediaItem, defaultFactory)
                } else {
                    defaultFactory.createMediaSource(mediaItem)
                }
            }
        }
    }

    private fun createExtractorsFactory(): ExtractorsFactory {
        return DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
    }

    @androidx.media3.common.util.UnstableApi
    private fun createRendersFactory(): RenderersFactory {
        return object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink = DefaultAudioSink.Builder(applicationContext)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessorChain(
                    DefaultAudioProcessorChain(
                        SonicAudioProcessor()
                    )
                )
                .build()
        }.setEnableDecoderFallback(true)
    }

    @Stable
    inner class Binder : AndroidBinder() {
        val player: ExoPlayer
            get() = this@PlayerService.player

        val cache: Cache
            get() = this@PlayerService.cache

        val mediaSession
            get() = this@PlayerService.mediaSession

        private val _sleepTimerMillisLeft = MutableStateFlow<Long?>(null)
        val sleepTimerMillisLeft: StateFlow<Long?> = _sleepTimerMillisLeft.asStateFlow()

        private var timerJob: Job? = null

        private var radioJob: Job? = null

        private val _isLoadingRadio = MutableStateFlow(false)
        val isLoadingRadio: StateFlow<Boolean> = _isLoadingRadio

        fun isRadioActiveOrLoading(): Boolean =
            _isLoadingRadio.value || radioJob?.isActive == true

        internal fun setLoadingRadio(loading: Boolean) {
            _isLoadingRadio.value = loading
        }

        fun getLiveCacheProgress(cacheKey: String): Pair<Long, Long>? =
            liveDownloadProgress[cacheKey]

        fun setBitmapListener(listener: ((Bitmap?) -> Unit)?) {
            bitmapProvider.listener = listener
        }

        fun startSleepTimer(delayMillis: Long) {
            timerJob?.cancel()
            _sleepTimerMillisLeft.value = delayMillis

            timerJob = coroutineScope.launch {
                var left = delayMillis
                while (isActive && left > 0) {
                    delay(1000L)
                    left -= 1000L
                    _sleepTimerMillisLeft.value = if (left > 0) left else null
                }
                if (isActive) {
                    val notification = NotificationCompat
                        .Builder(this@PlayerService, SLEEP_TIMER_NOTIFICATION_CHANNEL_ID)
                        .setContentTitle("Sleep timer ended")
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true)
                        .setOnlyAlertOnce(true)
                        .setShowWhen(true)
                        .setSmallIcon(R.drawable.app_icon)
                        .build()

                    notificationManager?.notify(SLEEP_TIMER_NOTIFICATION_ID, notification)

                    handler.post {
                        maybeSavePlayerQueue()
                        player.pause()
                        player.stop()
                        isNotificationStarted = false
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    _sleepTimerMillisLeft.value = null
                }
            }
        }

        fun cancelSleepTimer() {
            timerJob?.cancel()
            timerJob = null
            _sleepTimerMillisLeft.value = null
        }

        fun extendSleepTimer(additionalMillis: Long) {
            val currentLeft = _sleepTimerMillisLeft.value ?: 0L
            val newTotal = (currentLeft + additionalMillis).coerceAtLeast(10 * 60 * 1000L)
            startSleepTimer(newTotal)
        }

        fun setupRadio(endpoint: NavigationEndpoint.Endpoint.Watch?) =
            startRadio(endpoint = endpoint, justAdd = true)

        fun playRadio(endpoint: NavigationEndpoint.Endpoint.Watch?) =
            startRadio(endpoint = endpoint, justAdd = false)

        private fun startRadio(endpoint: NavigationEndpoint.Endpoint.Watch?, justAdd: Boolean) {
            radioJob?.cancel()
            radio = null

            val targetVideoId = endpoint?.videoId?.takeIf { it.isNotBlank() }
                ?: player.currentMediaItem?.mediaId?.takeIf { it.isNotBlank() }

            if (targetVideoId == null && endpoint?.playlistId.isNullOrBlank()) {
                _isLoadingRadio.value = false
                return
            }

            _isLoadingRadio.value = true
            radioJob = coroutineScope.launch(Dispatchers.Main) {
                try {
                    val ytRadio = YouTubeRadio(
                        targetVideoId,
                        endpoint?.playlistId,
                        endpoint?.playlistSetVideoId,
                        endpoint?.params
                    )

                    val rawItems = withContext(Dispatchers.IO) {
                        runCatching { ytRadio.process() }.getOrDefault(emptyList())
                    }

                    val items = if (justAdd) {
                        if (rawItems.isNotEmpty()) {
                            val firstId = rawItems.firstOrNull()?.mediaId
                            if (firstId == targetVideoId) rawItems.drop(1) else rawItems
                        } else emptyList()
                    } else {
                        rawItems
                    }

                    if (items.isNotEmpty()) {
                        if (justAdd) {
                            val existingIds = player.currentTimeline.mediaItems.map { it.mediaId }.toHashSet()
                            val uniqueItems = items.filter { existingIds.add(it.mediaId) }
                            val slots = (MAX_RADIO_QUEUE_SIZE - player.mediaItemCount).coerceAtLeast(0)
                            if (slots > 0 && uniqueItems.isNotEmpty()) {
                                player.addMediaItems(uniqueItems.take(slots))
                            }
                        } else {
                            player.forcePlayFromBeginning(items)
                        }
                    }

                    radio = ytRadio
                } finally {
                    _isLoadingRadio.value = false
                }
            }
        }

        fun stopRadio() {
            _isLoadingRadio.value = false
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
        override fun onSkipToQueueItem(id: Long) = runCatching {
            if (id in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(id.toInt())
            }
        }.let { }

        override fun onCustomAction(action: String, extras: Bundle?) {
            super.onCustomAction(action, extras)
            when (action) {
                "LIKE" -> likeAction()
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
                Action.like.value -> likeAction()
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
        context(context: Context)
        val pendingIntent: PendingIntent
            get() = PendingIntent.getBroadcast(
                context,
                value.hashCode(),
                Intent(value).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT.or(if (isAtLeastAndroid6) PendingIntent.FLAG_IMMUTABLE else 0)
            )

        companion object {
            val pause = Action("com.nanerbs25.vimusicrevamped.pause")
            val play = Action("com.nanerbs25.vimusicrevamped.play")
            val next = Action("com.nanerbs25.vimusicrevamped.next")
            val previous = Action("com.nanerbs25.vimusicrevamped.previous")
            val shuffle = Action("com.nanerbs25.vimusicrevamped.shuffle")
            val like = Action("com.nanerbs25.vimusicrevamped.like")
        }
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val NOTIFICATION_CHANNEL_ID = "default_channel_id"

        const val SLEEP_TIMER_NOTIFICATION_ID = 1002
        const val SLEEP_TIMER_NOTIFICATION_CHANNEL_ID = "sleep_timer_channel_id"

        private const val TAG = "PlayerService"
        const val MAX_RADIO_QUEUE_SIZE = 99

        @Volatile
        private var sharedCache: SimpleCache? = null

        @Synchronized
        fun getCache(context: Context): SimpleCache {
            sharedCache?.let { return it }

            val appContext = context.applicationContext
            val cacheEvictor = when (
                val size = appContext.preferences.getEnum(
                    exoPlayerDiskCacheMaxSizeKey,
                    ExoPlayerDiskCacheMaxSize.`2GB`
                )
            ) {
                ExoPlayerDiskCacheMaxSize.Unlimited -> NoOpCacheEvictor()
                else -> LeastRecentlyUsedCacheEvictor(size.bytes)
            }

            val directory = appContext.cacheDir.resolve("exoplayer").also { directory ->
                if (directory.exists()) return@also
                directory.mkdir()

                appContext.cacheDir.listFiles()?.forEach { file ->
                    if (file.isDirectory && file.name.length == 1 && file.name.isDigitsOnly() || file.extension == "uid") {
                        if (!file.renameTo(directory.resolve(file.name))) {
                            file.deleteRecursively()
                        }
                    }
                }

                appContext.filesDir.resolve("coil").deleteRecursively()
            }

            return SimpleCache(directory, cacheEvictor, StandaloneDatabaseProvider(appContext)).also {
                sharedCache = it
            }
        }
    }
}