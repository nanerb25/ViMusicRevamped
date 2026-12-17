@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "TYPEALIAS_EXPANSION_DEPRECATION")

package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.os.Bundle
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.service.LoginRequiredException
import com.nanerbs25.vimusicrevamped.service.PlayableFormatNotFoundException
import com.nanerbs25.vimusicrevamped.service.PlayerService
import com.nanerbs25.vimusicrevamped.service.UnplayableException
import com.nanerbs25.vimusicrevamped.service.VideoIdMismatchException
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.collapsedAnchor
import com.nanerbs25.vimusicrevamped.ui.components.rememberBottomSheetState
import com.nanerbs25.vimusicrevamped.ui.components.themed.BaseMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.SleepTimerDialog
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.PureBlackColorPalette
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.experimentalVideoPlaybackKey
import com.nanerbs25.vimusicrevamped.utils.forceSeekToNext
import com.nanerbs25.vimusicrevamped.utils.isLandscape
import com.nanerbs25.vimusicrevamped.utils.isLocalMp3ExtraKey
import com.nanerbs25.vimusicrevamped.utils.isVideoPlaybackExtraKey
import com.nanerbs25.vimusicrevamped.utils.playingFromNameExtraKey
import com.nanerbs25.vimusicrevamped.utils.playingFromTypeExtraKey
import com.nanerbs25.vimusicrevamped.utils.positionAndDurationState
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.seamlessPlay
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import com.nanerbs25.vimusicrevamped.utils.suggestedMediaItemExtraKey
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import com.nanerbs25.vimusicrevamped.utils.thumbnailAspectRatioExtraKey
import com.nanerbs25.vimusicrevamped.utils.toast
import it.vfsfitvnm.compose.routing.OnGlobalRoute
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.requests.commentsSummary
import it.vfsfitvnm.innertube.requests.visitorData
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException
import kotlin.math.absoluteValue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SwipeStepHolder {
    var prevStepPx = 1f
    var nextStepPx = 1f
}

@OptIn(UnstableApi::class)
@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun Player(
    isExpanded: Boolean,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val menuState = LocalMenuState.current
    val appearance = LocalAppearance.current
    val colorPalette = appearance.colorPalette
    val typography = appearance.typography
    val playerThumbnailShape = appearance.playerThumbnailShape
    val binder = LocalPlayerServiceBinder.current

    binder?.player ?: return

    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val context = LocalContext.current
    val screenHeightPx = windowInfo.containerSize.height.toFloat().coerceAtLeast(1f)
    val isPureBlack = colorPalette === PureBlackColorPalette

    var nullableMediaItem by remember {
        mutableStateOf(binder.player.currentMediaItem, neverEqualPolicy())
    }
    var previousMediaItem by remember { mutableStateOf<MediaItem?>(null) }
    var nextMediaItem by remember { mutableStateOf<MediaItem?>(null) }

    var suppressNextThumbnailTransition by remember { mutableStateOf(false) }
    var pendingSwipeOffsetReset by remember { mutableStateOf(false) }
    var swipeNavigationGeneration by remember { mutableIntStateOf(0) }
    var noAnimatedThumbnailMediaId by remember { mutableStateOf<String?>(null) }

    var shouldBePlaying by remember {
        mutableStateOf(binder.player.shouldBePlaying)
    }
    var currentPlaybackState by remember {
        mutableIntStateOf(binder.player.playbackState)
    }
    var currentPlaybackError by remember {
        mutableStateOf<PlaybackException?>(binder.player.playerError)
    }
    var videoAspectRatio by remember {
        mutableStateOf<Float?>(
            binder.player.videoSize.let { size ->
                if (size.width > 0 && size.height > 0) {
                    ((size.width.toFloat() * size.pixelWidthHeightRatio) / size.height.toFloat())
                        .takeIf { it.isFinite() && it > 0f }
                        ?.coerceIn(0.4f, 2.5f)
                } else null
            }
        )
    }

    val artworkOffset = remember { Animatable(0f) }
    val offsetY = remember { Animatable(screenHeightPx) }
    val artworkAnimationScope = rememberCoroutineScope()

    LaunchedEffect(isExpanded, screenHeightPx) {
        if (isExpanded) {
            offsetY.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 420f))
        } else {
            offsetY.animateTo(screenHeightPx, tween(260))
        }
    }

    fun updateAdjacentMediaItems(player: Player) {
        val count = player.mediaItemCount
        if (count <= 1) {
            previousMediaItem = null
            nextMediaItem = null
            return
        }
        val prevIdx = if (player.hasPreviousMediaItem()) player.previousMediaItemIndex else count - 1
        previousMediaItem = if (prevIdx in 0 until count) player.getMediaItemAt(prevIdx) else null

        val nextIdx = if (player.hasNextMediaItem()) player.nextMediaItemIndex else 0
        nextMediaItem = if (nextIdx in 0 until count) player.getMediaItemAt(nextIdx) else null
    }

    LaunchedEffect(binder.player) {
        updateAdjacentMediaItems(binder.player)
    }

    binder.player.DisposableListener {
        object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (suppressNextThumbnailTransition) {
                    noAnimatedThumbnailMediaId = mediaItem?.mediaId
                    suppressNextThumbnailTransition = false
                } else {
                    noAnimatedThumbnailMediaId = null
                }
                nullableMediaItem = mediaItem
                currentPlaybackError = binder.player.playerError
                videoAspectRatio = null
                updateAdjacentMediaItems(binder.player)
                if (pendingSwipeOffsetReset) {
                    pendingSwipeOffsetReset = false
                    artworkAnimationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        artworkOffset.snapTo(0f)
                    }
                }
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                nullableMediaItem = binder.player.currentMediaItem
                updateAdjacentMediaItems(binder.player)
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                nullableMediaItem = binder.player.currentMediaItem
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                updateAdjacentMediaItems(binder.player)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                updateAdjacentMediaItems(binder.player)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
                currentPlaybackState = playbackState
                currentPlaybackError = binder.player.playerError
            }

            override fun onPlayerError(error: PlaybackException) {
                currentPlaybackError = error
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                    if (ratio.isFinite() && ratio > 0f) {
                        videoAspectRatio = ratio.coerceIn(0.4f, 2.5f)
                    }
                }
            }
        }
    }

    val mediaItem = nullableMediaItem ?: return

    val animatedSpotifyTint by animateColorAsState(
        targetValue = colorPalette.background2,
        animationSpec = tween(durationMillis = 350),
        label = "SpotifyExpandedPlayerTint"
    )

    val animatedBottomShade by animateColorAsState(
        targetValue = when {
            isPureBlack -> Color.Black
            colorPalette.isDark -> colorPalette.background0
            else -> colorPalette.background1
        },
        animationSpec = tween(durationMillis = 350),
        label = "SpotifyExpandedPlayerBottomShade"
    )

    val primaryHeaderColor = if (colorPalette.isDark) Color.White else colorPalette.text
    val secondaryHeaderColor = if (colorPalette.isDark) Color.White.copy(alpha = 0.72f) else colorPalette.textSecondary

    val windowInsets = WindowInsets.systemBars
    val horizontalBottomPaddingValues = windowInsets
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        .asPaddingValues()

    val currentOffset = offsetY.value
    val expansionProgress = (1f - currentOffset / screenHeightPx).coerceIn(0f, 1f)

    if (expansionProgress <= 0.001f && !isExpanded) return

    if (isExpanded) {
        BackHandler(onBack = onCollapse)
    }

    OnGlobalRoute {
        onCollapse()
    }

    val (isFullscreen, setFullscreen) = rememberSaveable { mutableStateOf(false) }

    if (isFullscreen) {
        FullscreenVideoPlayer(onExit = { setFullscreen(false) })
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { })
            }
            .graphicsLayer {
                translationY = currentOffset.coerceAtLeast(0f)
            }
    ) {
        var isShowingLyrics by rememberSaveable { mutableStateOf(false) }
        var isShowingStatsForNerds by rememberSaveable { mutableStateOf(false) }
        var isShowingSleepTimerDialog by rememberSaveable { mutableStateOf(false) }
        var isShowingComments by rememberSaveable { mutableStateOf(false) }

        val queueBottomSheetState = rememberBottomSheetState(
            dismissedBound = 0.dp,
            collapsedBound = 72.dp,
            expandedBound = maxHeight,
            initialAnchor = collapsedAnchor
        )

        val isExperimentalVideoEnabled by rememberPreference(experimentalVideoPlaybackKey, false)

        val isLocalSong = remember(mediaItem) {
            mediaItem.mediaMetadata.extras?.getBoolean(isLocalMp3ExtraKey) == true
        }

        val isVideoPlayback =
            !isLocalSong && isExperimentalVideoEnabled &&
                    mediaItem.mediaMetadata.extras?.getBoolean(isVideoPlaybackExtraKey) == true

        var commentsSummary by remember(mediaItem.mediaId) {
            mutableStateOf<Innertube.CommentsSummary?>(null)
        }

        LaunchedEffect(mediaItem.mediaId, isLocalSong) {
            if (isLocalSong || mediaItem.mediaId.isBlank()) {
                commentsSummary = Innertube.CommentsSummary(
                    isEnabled = false,
                    commentCountText = null,
                    continuation = null,
                    sortOptions = emptyList()
                )
                return@LaunchedEffect
            }
            commentsSummary = null
            val summary = withContext(Dispatchers.IO) {
                Innertube.commentsSummary(mediaItem.mediaId)?.getOrNull()
            }
            commentsSummary = summary ?: Innertube.CommentsSummary(
                isEnabled = false,
                commentCountText = null,
                continuation = null,
                sortOptions = emptyList()
            )
        }

        LaunchedEffect(mediaItem.mediaId, commentsSummary?.isEnabled) {
            if (commentsSummary?.isEnabled != true) {
                isShowingComments = false
            }
        }

        val backdropBrush = remember(animatedSpotifyTint, animatedBottomShade, isPureBlack) {
            if (isPureBlack) {
                Brush.verticalGradient(
                    0.0f to Color.Black,
                    1.0f to Color.Black
                )
            } else {
                Brush.verticalGradient(
                    0.0f to animatedSpotifyTint,
                    0.55f to animatedSpotifyTint,
                    1.0f to animatedBottomShade
                )
            }
        }

        val containerModifier = Modifier
            .background(backdropBrush)
            .padding(
                windowInsets
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    .asPaddingValues()
            )
            .padding(
                bottom = horizontalBottomPaddingValues.calculateBottomPadding()
            )

        val isSuggestedPlayback = remember(mediaItem) {
            mediaItem.mediaMetadata.extras?.let { extras ->
                val playingFromType = extras.getString(playingFromTypeExtraKey)
                extras.getBoolean(suggestedMediaItemExtraKey) &&
                        !extras.getBoolean("isFromPersistentQueue") &&
                        playingFromType.isNullOrBlank()
            } == true
        }

        val currentVideoAspectRatio = videoAspectRatio
        val thumbnailAspectRatio = if (isVideoPlayback && currentVideoAspectRatio != null) {
            currentVideoAspectRatio
        } else {
            mediaItem.mediaMetadata.extras
                ?.getFloat(thumbnailAspectRatioExtraKey, if (isVideoPlayback) 16f / 9f else 1f)
                ?.takeIf { it.isFinite() && it > 0f }
                ?.coerceIn(0.5f, 2.5f)
                ?: if (isVideoPlayback) 16f / 9f else 1f
        }

        val toggleVideoPlaybackMode: () -> Unit = {
            val player = binder.player
            val idx = player.currentMediaItemIndex
            val currentItem = player.currentMediaItem ?: mediaItem
            if (idx in 0 until player.mediaItemCount) {
                val mediaId = currentItem.mediaId
                val targetVideo = !isVideoPlayback
                val updatedExtras = Bundle(currentItem.mediaMetadata.extras ?: Bundle()).apply {
                    putBoolean(isVideoPlaybackExtraKey, targetVideo)
                    remove("musicVideoId")
                }
                val updatedItem = currentItem.buildUpon()
                    .setCustomCacheKey(if (targetVideo) "$mediaId:video" else mediaId)
                    .setMediaMetadata(
                        currentItem.mediaMetadata.buildUpon().setExtras(updatedExtras).build()
                    )
                    .build()
                val pos = player.currentPosition.coerceAtLeast(0L)
                val wasPlaying = player.playWhenReady
                currentPlaybackError = null
                videoAspectRatio = null
                nullableMediaItem = updatedItem
                player.replaceMediaItem(idx, updatedItem)
                player.seekTo(idx, pos)
                player.playWhenReady = wasPlaying
                player.prepare()
            }
        }

        val currentPreviousMediaItem by rememberUpdatedState(previousMediaItem)
        val currentNextMediaItem by rememberUpdatedState(nextMediaItem)

        val playerSongThumbnailSizeDp = Dimensions.thumbnails.player.song
        val previewThumbnailSizePx = remember(density, playerSongThumbnailSizeDp) {
            with(density) { (playerSongThumbnailSizeDp - 64.dp).roundToPx() }
        }
        val artworkWidthPx = remember { mutableIntStateOf(1) }
        val swipeStepHolder = remember { SwipeStepHolder() }

        val artworkSwipeModifier = Modifier
            .onSizeChanged { artworkWidthPx.intValue = it.width }
            .pointerInput(mediaItem.mediaId) {
                var dragOffset = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        pendingSwipeOffsetReset = false
                        dragOffset = artworkOffset.value
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val hasTarget = ((dragOffset + dragAmount) < 0f && currentNextMediaItem != null) ||
                                ((dragOffset + dragAmount) > 0f && currentPreviousMediaItem != null)
                        dragOffset += if (hasTarget) dragAmount else dragAmount * 0.25f
                        artworkAnimationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            artworkOffset.snapTo(dragOffset)
                        }
                    },
                    onDragCancel = {
                        artworkAnimationScope.launch { artworkOffset.animateTo(0f, spring()) }
                    },
                    onDragEnd = {
                        val nextThreshold = swipeStepHolder.nextStepPx * 0.28f
                        val prevThreshold = swipeStepHolder.prevStepPx * 0.28f
                        val direction = when {
                            currentNextMediaItem != null && dragOffset <= -nextThreshold -> -1
                            currentPreviousMediaItem != null && dragOffset >= prevThreshold -> 1
                            else -> 0
                        }

                        artworkAnimationScope.launch {
                            if (direction == 0) {
                                artworkOffset.animateTo(0f, spring())
                            } else {
                                val targetStep = if (direction < 0) {
                                    swipeStepHolder.nextStepPx
                                } else {
                                    swipeStepHolder.prevStepPx
                                }
                                val exitOffset = if (direction < 0) -targetStep else targetStep
                                artworkOffset.animateTo(exitOffset, tween(175))
                                suppressNextThumbnailTransition = true
                                pendingSwipeOffsetReset = true
                                val transitionGeneration = ++swipeNavigationGeneration
                                if (direction < 0) {
                                    binder.player.forceSeekToNext()
                                } else if (binder.player.hasPreviousMediaItem()) {
                                    binder.player.seekToPreviousMediaItem()
                                } else if (binder.player.mediaItemCount > 0) {
                                    binder.player.seekTo(binder.player.mediaItemCount - 1, C.TIME_UNSET)
                                }
                                artworkAnimationScope.launch {
                                    delay(400.milliseconds)
                                    if (swipeNavigationGeneration == transitionGeneration) {
                                        if (pendingSwipeOffsetReset) {
                                            artworkOffset.snapTo(0f)
                                            pendingSwipeOffsetReset = false
                                        }
                                        suppressNextThumbnailTransition = false
                                        noAnimatedThumbnailMediaId = null
                                    }
                                }
                            }
                        }
                    }
                )
            }
            .graphicsLayer {
                val isSuppressed = suppressNextThumbnailTransition ||
                        noAnimatedThumbnailMediaId == mediaItem.mediaId
                if (isSuppressed) {
                    translationX = 0f
                    scaleX = 1f
                    scaleY = 1f
                } else {
                    val step = if (artworkOffset.value < 0f) {
                        swipeStepHolder.nextStepPx
                    } else {
                        swipeStepHolder.prevStepPx
                    }.coerceAtLeast(artworkWidthPx.intValue.toFloat().coerceAtLeast(1f))
                    val shrink = (artworkOffset.value.absoluteValue / step).coerceIn(0f, 1f)
                    translationX = artworkOffset.value
                    scaleX = 1f - shrink * 0.14f
                    scaleY = 1f - shrink * 0.14f
                }
            }

        val headerDragModifier = Modifier.pointerInput(screenHeightPx) {
            val velocityTracker = VelocityTracker()
            detectVerticalDragGestures(
                onDragStart = { velocityTracker.resetTracking() },
                onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    velocityTracker.addPointerInputChange(change)
                    val newY = (offsetY.value + dragAmount).coerceAtLeast(0f)
                    artworkAnimationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        offsetY.snapTo(newY)
                    }
                },
                onDragCancel = {
                    velocityTracker.resetTracking()
                    artworkAnimationScope.launch {
                        offsetY.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 420f))
                    }
                },
                onDragEnd = {
                    val velocityY = velocityTracker.calculateVelocity().y
                    velocityTracker.resetTracking()
                    val threshold = screenHeightPx * 0.28f
                    if (offsetY.value >= threshold || velocityY > 600f) {
                        artworkAnimationScope.launch {
                            offsetY.animateTo(screenHeightPx, tween(200))
                            onCollapse()
                        }
                    } else {
                        artworkAnimationScope.launch {
                            offsetY.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 420f))
                        }
                    }
                }
            )
        }

        val thumbnailContent: @Composable (modifier: Modifier) -> Unit = { thumbnailModifier ->
            val swipeableModifier = thumbnailModifier.then(artworkSwipeModifier)
            Box(
                contentAlignment = Alignment.Center,
                modifier = swipeableModifier
            ) {
                if (isVideoPlayback) {
                    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
                    var seekAnimationText by remember { mutableStateOf<String?>(null) }
                    var seekAnimationSide by remember { mutableStateOf(Alignment.CenterStart) }

                    LaunchedEffect(seekAnimationText) {
                        if (seekAnimationText != null) {
                            delay(600.milliseconds)
                            seekAnimationText = null
                        }
                    }

                    // Single owner for attaching and clearing the video TextureView
                    DisposableEffect(binder.player, textureViewRef) {
                        val view = textureViewRef
                        if (view != null) {
                            binder.player.setVideoTextureView(view)
                        }
                        onDispose {
                            if (view != null) {
                                binder.player.clearVideoTextureView(view)
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .shadow(16.dp, playerThumbnailShape)
                            .clip(playerThumbnailShape)
                            .background(Color.Black)
                            .pointerInput(isShowingLyrics) {
                                detectTapGestures(
                                    onTap = { },
                                    onLongPress = { isShowingStatsForNerds = true },
                                    onDoubleTap = { offset ->
                                        val width = size.width
                                        if (offset.x < width / 2f) {
                                            binder.player.seekTo((binder.player.currentPosition - 10_000L).coerceAtLeast(0L))
                                            seekAnimationText = "-10s"
                                            seekAnimationSide = Alignment.CenterStart
                                        } else {
                                            val maxPos = binder.player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                            binder.player.seekTo((binder.player.currentPosition + 10_000L).coerceAtMost(maxPos))
                                            seekAnimationText = "+10s"
                                            seekAnimationSide = Alignment.CenterEnd
                                        }
                                    }
                                )
                            }
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).also { view ->
                                    textureViewRef = view
                                }
                            },
                            modifier = Modifier.aspectRatio(currentVideoAspectRatio ?: thumbnailAspectRatio)
                        )

                        Box(
                            contentAlignment = seekAnimationSide,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp)
                        ) {
                            AnimatedVisibility(
                                visible = seekAnimationText != null,
                                enter = fadeIn(tween(150)),
                                exit = fadeOut(tween(200))
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                ) {
                                    BasicText(
                                        text = seekAnimationText.orEmpty(),
                                        style = typography.s.semiBold.color(Color.White)
                                    )
                                }
                            }
                        }

                        if ((currentPlaybackState == Player.STATE_BUFFERING ||
                                    (currentPlaybackState == Player.STATE_IDLE && shouldBePlaying)) &&
                            currentPlaybackError == null
                        ) {
                            CircularWavyProgressIndicator()
                        }

                        StatsForNerds(
                            mediaId = mediaItem.mediaId,
                            isDisplayed = isShowingStatsForNerds && currentPlaybackError == null,
                            onDismiss = { isShowingStatsForNerds = false }
                        )

                        PlaybackError(
                            isDisplayed = currentPlaybackError != null,
                            messageProvider = {
                                when (currentPlaybackError?.cause?.cause) {
                                    is UnresolvedAddressException, is UnknownHostException ->
                                        "A network error has occurred"
                                    is PlayableFormatNotFoundException ->
                                        "Couldn't find a playable video format"
                                    is UnplayableException ->
                                        "The original video source of this song has been deleted"
                                    is LoginRequiredException ->
                                        "This video cannot be played due to server restrictions"
                                    is VideoIdMismatchException ->
                                        "Video ID mismatch or expired session. Retrying..."
                                    else ->
                                        "An unknown playback error has occurred"
                                }
                            },
                            onDismiss = {
                                val errorCause = currentPlaybackError?.cause?.cause
                                currentPlaybackError = null
                                artworkAnimationScope.launch {
                                    if (errorCause is VideoIdMismatchException) {
                                        Innertube.visitorData = Innertube.visitorData().getOrNull()
                                    }
                                    binder.player.prepare()
                                    binder.player.play()
                                }
                            }
                        )
                    }
                } else {
                    Thumbnail(
                        isShowingLyrics = isShowingLyrics,
                        onShowLyrics = { isShowingLyrics = it },
                        isShowingStatsForNerds = isShowingStatsForNerds,
                        onShowStatsForNerds = { isShowingStatsForNerds = it },
                        skipTransitionForMediaId = noAnimatedThumbnailMediaId,
                        shape = playerThumbnailShape,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isExperimentalVideoEnabled && isVideoPlayback) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .animatedClickable(onClick = { setFullscreen(true) })
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.expand),
                            contentDescription = "Fullscreen",
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .animatedClickable(
                                onClick = {
                                    toggleVideoPlaybackMode()
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.musical_notes),
                            contentDescription = "Switch to audio",
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(13.dp)
                        )
                        BasicText(
                            text = "Audio",
                            style = typography.xxs.semiBold.copy(color = Color.White)
                        )
                    }
                }
            }
        }

        val isCompactLandscape = maxHeight < 500.dp
        val isTabletLandscape = maxWidth >= 840.dp && maxHeight >= 500.dp

        val landscapeArtworkWeight = when {
            isCompactLandscape && isVideoPlayback -> 0.48f
            isCompactLandscape -> 0.44f
            isTabletLandscape -> 1.08f
            else -> 1f
        }
        val landscapeControlsWeight = when {
            isCompactLandscape && isVideoPlayback -> 0.52f
            isCompactLandscape -> 0.56f
            isTabletLandscape -> 0.92f
            else -> 1f
        }
        val landscapeQueueWidthFraction = when {
            isCompactLandscape && isVideoPlayback -> 0.52f
            isCompactLandscape -> 0.56f
            isTabletLandscape -> 0.46f
            else -> 0.5f
        }

        if (isLandscape) {
            val horizontalOuterPadding = when {
                isTabletLandscape -> Dimensions.pageHorizontalPadding * 1.5f
                isCompactLandscape -> 12.dp
                else -> Dimensions.pageHorizontalPadding
            }
            val paneSpacing = when {
                isTabletLandscape -> Dimensions.pageHorizontalPadding * 1.5f
                isCompactLandscape -> 12.dp
                else -> Dimensions.pageHorizontalPadding
            }
            val topBarHeight = if (isCompactLandscape) 40.dp else Dimensions.touchTarget
            val artworkHorizontalMargin = when {
                isCompactLandscape -> 12.dp
                isTabletLandscape -> 32.dp
                else -> 24.dp
            }
            val artworkMaxWidth = when {
                isTabletLandscape -> 560.dp
                isCompactLandscape -> Dp.Unspecified
                else -> 440.dp
            }
            val controlsMaxWidth = when {
                isTabletLandscape -> 500.dp
                isCompactLandscape -> Dp.Unspecified
                else -> 440.dp
            }

            Column(
                modifier = containerModifier.fillMaxSize()
            ) {
                // Adaptive Top Header
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topBarHeight)
                        .padding(horizontal = horizontalOuterPadding / 2)
                ) {
                    if (isSuggestedPlayback) {
                        Text(
                            text = "Recommended For You",
                            style = (if (isCompactLandscape) typography.xs else typography.s)
                                .semiBold.color(primaryHeaderColor),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 56.dp)
                        )
                    } else {
                        val extras = mediaItem.mediaMetadata.extras
                        val playingFromType = extras?.getString(playingFromTypeExtraKey)
                        val playingFromName = extras?.getString(playingFromNameExtraKey)

                        if (playingFromType != null) {
                            val displayPlayingFromType = when (playingFromType.lowercase()) {
                                "daily_radio" -> "DAILY RADIO"
                                "daily_mix" -> "DAILY MIX"
                                else -> playingFromType.uppercase()
                            }
                            if (isCompactLandscape) {
                                val summaryText = if (!playingFromName.isNullOrBlank()) {
                                    val formattedName = if (playingFromType.equals("search", ignoreCase = true)) {
                                        "\"$playingFromName\""
                                    } else {
                                        playingFromName
                                    }
                                    "$displayPlayingFromType • $formattedName"
                                } else {
                                    "PLAYING FROM $displayPlayingFromType"
                                }
                                Text(
                                    text = summaryText,
                                    style = typography.xxs.semiBold.color(secondaryHeaderColor),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 56.dp)
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 56.dp)
                                ) {
                                    Text(
                                        text = "PLAYING FROM $displayPlayingFromType",
                                        style = typography.xxs.semiBold.color(secondaryHeaderColor),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!playingFromName.isNullOrBlank()) {
                                        val displayPlayingFromName = if (playingFromType.equals("search", ignoreCase = true)) {
                                            "\"$playingFromName\""
                                        } else {
                                            playingFromName
                                        }
                                        Text(
                                            text = displayPlayingFromName,
                                            style = typography.xs.semiBold.color(primaryHeaderColor),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        IconButton(
                            onClick = onCollapse,
                            modifier = Modifier.size(topBarHeight)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.chevron_down),
                                contentDescription = "Collapse player",
                                tint = primaryHeaderColor,
                                modifier = Modifier.size(if (isCompactLandscape) 20.dp else 22.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                menuState.display {
                                    PlayerMenu(
                                        onDismiss = menuState::hide,
                                        mediaItem = mediaItem,
                                        binder = binder,
                                        onShowSleepTimer = { isShowingSleepTimerDialog = true }
                                    )
                                }
                            },
                            modifier = Modifier.size(topBarHeight)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ellipsis_horizontal),
                                contentDescription = "More options",
                                tint = primaryHeaderColor,
                                modifier = Modifier.size(if (isCompactLandscape) 20.dp else 22.dp)
                            )
                        }
                    }
                }

                // Main Split Content
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(paneSpacing),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(
                            start = horizontalOuterPadding,
                            end = horizontalOuterPadding,
                            top = if (isCompactLandscape) 4.dp else Dimensions.itemsVerticalPadding,
                            bottom = if (isCompactLandscape) 8.dp else Dimensions.itemsVerticalPadding
                        )
                ) {
                    // Left Pane: Artwork / Video / Lyrics
                    BoxWithConstraints(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(landscapeArtworkWeight)
                            .fillMaxHeight()
                            .then(
                                if (artworkMaxWidth != Dp.Unspecified) {
                                    Modifier.widthIn(max = artworkMaxWidth)
                                } else {
                                    Modifier
                                }
                            )
                            .clipToBounds()
                    ) {
                        if (isShowingLyrics) {
                            Lyrics(
                                mediaId = mediaItem.mediaId,
                                isDisplayed = true,
                                onDismiss = { isShowingLyrics = false },
                                ensureSongInserted = { query { Database.insert(mediaItem) } },
                                size = maxHeight,
                                mediaMetadataProvider = mediaItem::mediaMetadata,
                                durationProvider = binder.player::getDuration,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(playerThumbnailShape)
                            )
                        } else {
                            ArtworkCarousel(
                                containerWidth = maxWidth,
                                containerHeight = maxHeight,
                                horizontalMargin = artworkHorizontalMargin,
                                previousMediaItem = previousMediaItem,
                                nextMediaItem = nextMediaItem,
                                thumbnailAspectRatio = thumbnailAspectRatio,
                                previewThumbnailSizePx = previewThumbnailSizePx,
                                artworkOffset = artworkOffset,
                                swipeStepHolder = swipeStepHolder,
                                density = density,
                                playerThumbnailShape = playerThumbnailShape,
                                thumbnailContent = thumbnailContent
                            )
                        }
                    }

                    // Right Pane: Controls (with clearance for collapsed Queue bar)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(landscapeControlsWeight)
                            .fillMaxHeight()
                            .padding(
                                bottom = if (isTabletLandscape) 80.dp else 68.dp
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (controlsMaxWidth != Dp.Unspecified) {
                                        Modifier.widthIn(max = controlsMaxWidth)
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            ControlsContainer(
                                binder = binder,
                                mediaItem = mediaItem,
                                shouldBePlaying = shouldBePlaying,
                                modifier = Modifier.fillMaxWidth(),
                                showRecommendedLabel = false,
                                isShowingLyrics = isShowingLyrics
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = containerModifier.fillMaxSize()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(headerDragModifier)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = Dimensions.itemInfoSpacing)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(secondaryHeaderColor.copy(alpha = 0.45f))
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(Dimensions.touchTarget)
                    ) {
                        if (isSuggestedPlayback) {
                            Text(
                                text = "Recommended For You",
                                style = typography.s.semiBold.color(primaryHeaderColor),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 56.dp)
                            )
                        } else {
                            val extras = mediaItem.mediaMetadata.extras
                            val playingFromType = extras?.getString(playingFromTypeExtraKey)
                            val playingFromName = extras?.getString(playingFromNameExtraKey)

                            if (playingFromType != null) {
                                val displayPlayingFromType = when (playingFromType.lowercase()) {
                                    "daily_radio" -> "DAILY RADIO"
                                    "daily_mix" -> "DAILY MIX"
                                    else -> playingFromType.uppercase()
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 56.dp)
                                ) {
                                    Text(
                                        text = "PLAYING FROM $displayPlayingFromType",
                                        style = typography.xxs.semiBold.color(secondaryHeaderColor),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!playingFromName.isNullOrBlank()) {
                                        val displayPlayingFromName = if (playingFromType.equals("search", ignoreCase = true)) {
                                            "\"$playingFromName\""
                                        } else {
                                            playingFromName
                                        }
                                        Text(
                                            text = displayPlayingFromName,
                                            style = typography.xs.semiBold.color(primaryHeaderColor),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = Dimensions.itemInfoSpacing)
                        ) {
                            IconButton(
                                onClick = onCollapse,
                                modifier = Modifier.size(Dimensions.touchTarget)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.chevron_down),
                                    contentDescription = "Collapse player",
                                    tint = primaryHeaderColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    menuState.display {
                                        PlayerMenu(
                                            onDismiss = menuState::hide,
                                            mediaItem = mediaItem,
                                            binder = binder,
                                            onShowSleepTimer = { isShowingSleepTimerDialog = true }
                                        )
                                    }
                                },
                                modifier = Modifier.size(Dimensions.touchTarget)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ellipsis_horizontal),
                                    contentDescription = "More options",
                                    tint = primaryHeaderColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clipToBounds()
                ) {
                    if (isShowingLyrics) {
                        Lyrics(
                            mediaId = mediaItem.mediaId,
                            isDisplayed = true,
                            onDismiss = { isShowingLyrics = false },
                            ensureSongInserted = { query { Database.insert(mediaItem) } },
                            size = maxHeight,
                            mediaMetadataProvider = mediaItem::mediaMetadata,
                            durationProvider = binder.player::getDuration,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = Dimensions.screenHorizontalPadding)
                                .clip(playerThumbnailShape)
                        )
                    } else {
                        ArtworkCarousel(
                            containerWidth = maxWidth,
                            containerHeight = maxHeight,
                            horizontalMargin = Dimensions.pageHorizontalPadding * 1.6f,
                            previousMediaItem = previousMediaItem,
                            nextMediaItem = nextMediaItem,
                            thumbnailAspectRatio = thumbnailAspectRatio,
                            previewThumbnailSizePx = previewThumbnailSizePx,
                            artworkOffset = artworkOffset,
                            swipeStepHolder = swipeStepHolder,
                            density = density,
                            playerThumbnailShape = playerThumbnailShape,
                            thumbnailContent = thumbnailContent
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = Dimensions.sectionContentSpacing,
                            vertical = Dimensions.sectionContentSpacing
                        )
                ) {
                    ControlsContainer(
                        binder = binder,
                        mediaItem = mediaItem,
                        shouldBePlaying = shouldBePlaying,
                        modifier = Modifier.fillMaxWidth(),
                        showRecommendedLabel = false,
                        isShowingLyrics = isShowingLyrics
                    )
                }
            }
        }

        Queue(
            layoutState = queueBottomSheetState,
            backgroundColorProvider = { animatedBottomShade },
            onShowLyrics = { isShowingLyrics = !isShowingLyrics },
            isShowingLyrics = isShowingLyrics,
            onShare = {
                val mediaId = mediaItem.mediaId
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=$mediaId")
                }
                context.startActivity(Intent.createChooser(sendIntent, null))
            },
            onShowSleepTimer = { isShowingSleepTimerDialog = true },
            commentsEnabled = commentsSummary?.isEnabled == true,
            isShowingComments = isShowingComments,
            onShowComments = {
                if (commentsSummary?.isEnabled == true) {
                    isShowingComments = true
                }
            },
            modifier = Modifier
                .then(
                    if (isLandscape) {
                        Modifier
                            .align(Alignment.BottomEnd)
                            .fillMaxWidth(landscapeQueueWidthFraction)
                    } else {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    }
                )
        )

        val activeCommentsSummary = commentsSummary
        if (isShowingComments && activeCommentsSummary?.isEnabled == true) {
            CommentsSheet(
                videoId = mediaItem.mediaId,
                songTitle = mediaItem.mediaMetadata.title?.toString(),
                summary = activeCommentsSummary,
                onDismiss = { isShowingComments = false }
            )
        }

        if (isShowingSleepTimerDialog) {
            val sleepTimerMillisLeft = binder.sleepTimerMillisLeft?.collectAsState()?.value
            SleepTimerDialog(
                binder = binder,
                sleepTimerMillisLeft = sleepTimerMillisLeft,
                onDismiss = { isShowingSleepTimerDialog = false }
            )
        }
    }
}

@Composable
private fun ArtworkCarousel(
    containerWidth: Dp,
    containerHeight: Dp,
    horizontalMargin: Dp,
    previousMediaItem: MediaItem?,
    nextMediaItem: MediaItem?,
    thumbnailAspectRatio: Float,
    previewThumbnailSizePx: Int,
    artworkOffset: Animatable<Float, *>,
    swipeStepHolder: SwipeStepHolder,
    density: Density,
    playerThumbnailShape: Shape,
    thumbnailContent: @Composable (modifier: Modifier) -> Unit
) {
    val adaptiveMargin = maxOf(horizontalMargin, containerWidth * 0.08f)
    val availableWidth = (containerWidth - adaptiveMargin).coerceAtLeast(1.dp)
    val maxHeightAllowed = containerHeight * 0.92f
    val artworkHeight = minOf(maxHeightAllowed, availableWidth / thumbnailAspectRatio).coerceAtLeast(1.dp)
    val artworkWidth = (artworkHeight * thumbnailAspectRatio).coerceAtMost(availableWidth)

    val pageStridePx = with(density) { containerWidth.toPx() }.coerceAtLeast(1f)
    swipeStepHolder.prevStepPx = pageStridePx
    swipeStepHolder.nextStepPx = pageStridePx

    val currentOffset = artworkOffset.value

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        if (previousMediaItem != null) {
            val prevUri = remember(previousMediaItem.mediaId) {
                previousMediaItem.mediaMetadata.artworkUri.thumbnail(previewThumbnailSizePx)
            }
            AsyncImage(
                model = prevUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(artworkWidth, artworkHeight)
                    .graphicsLayer {
                        val progress = (currentOffset / pageStridePx).coerceIn(0f, 1f)
                        translationX = -pageStridePx + currentOffset
                        val scale = 0.92f + progress * 0.08f
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(playerThumbnailShape)
            )
        }

        if (nextMediaItem != null) {
            val nextUri = remember(nextMediaItem.mediaId) {
                nextMediaItem.mediaMetadata.artworkUri.thumbnail(previewThumbnailSizePx)
            }
            AsyncImage(
                model = nextUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(artworkWidth, artworkHeight)
                    .graphicsLayer {
                        val progress = (-currentOffset / pageStridePx).coerceIn(0f, 1f)
                        translationX = pageStridePx + currentOffset
                        val scale = 0.92f + progress * 0.08f
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(playerThumbnailShape)
            )
        }

        thumbnailContent(
            Modifier.size(artworkWidth, artworkHeight)
        )
    }
}

@Composable
private fun ControlsContainer(
    binder: PlayerService.Binder,
    mediaItem: MediaItem,
    shouldBePlaying: Boolean,
    modifier: Modifier = Modifier,
    showRecommendedLabel: Boolean = false,
    isShowingLyrics: Boolean = false
) {
    val positionAndDuration by binder.player.positionAndDurationState()
    Controls(
        mediaId = mediaItem.mediaId,
        title = mediaItem.mediaMetadata.title?.toString(),
        artist = mediaItem.mediaMetadata.artist?.toString(),
        artistId = mediaItem.mediaMetadata.extras?.getStringArrayList("artistIds")?.firstOrNull(),
        shouldBePlaying = shouldBePlaying,
        position = positionAndDuration.first,
        duration = positionAndDuration.second,
        modifier = modifier,
        showRecommendedLabel = showRecommendedLabel,
        isShowingLyrics = isShowingLyrics
    )
}

@OptIn(UnstableApi::class)
@ExperimentalAnimationApi
@Composable
private fun PlayerMenu(
    binder: PlayerService.Binder,
    mediaItem: MediaItem,
    onShowSleepTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val activityResultLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    BaseMediaItemMenu(
        mediaItem = mediaItem,
        onStartRadio = {
            binder.stopRadio()
            binder.player.seamlessPlay(mediaItem)
            binder.setupRadio(NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId))
        },
        onGoToEqualizer = {
            try {
                activityResultLauncher.launch(
                    Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, binder.player.audioSessionId)
                        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                        putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                    }
                )
            } catch (_: ActivityNotFoundException) {
                context.toast("Couldn't find an application to equalize audio")
            }
        },
        onShowSleepTimer = onShowSleepTimer,
        showAudioQuality = true,
        onDismiss = onDismiss
    )
}