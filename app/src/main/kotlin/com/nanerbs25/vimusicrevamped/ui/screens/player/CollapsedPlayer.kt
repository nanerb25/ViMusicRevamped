package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.service.PlayerService
import com.nanerbs25.vimusicrevamped.ui.components.MusicBars
import com.nanerbs25.vimusicrevamped.ui.components.themed.BottomNavigationBarHeight
import com.nanerbs25.vimusicrevamped.ui.components.themed.ScrollingText
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.collapsedPlayerContainer
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.forceSeekToNext
import com.nanerbs25.vimusicrevamped.utils.positionAndDurationState
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue

@Composable
fun CollapsedPlayer(
    binder: PlayerService.Binder,
    mediaItem: MediaItem,
    shouldBePlaying: Boolean,
    currentPlaybackState: Int,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val windowInsets = WindowInsets.systemBars
    val bottomInset = windowInsets
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    // Track active MediaItem directly from Player.Listener so swipe transitions never lag behind parent recomposition
    var activeMediaItem by remember {
        mutableStateOf(binder.player.currentMediaItem ?: mediaItem, neverEqualPolicy())
    }

    LaunchedEffect(mediaItem) {
        val playerCurrent = binder.player.currentMediaItem
        activeMediaItem = playerCurrent ?: mediaItem
    }

    val likedAt by remember(activeMediaItem.mediaId) {
        Database.likedAt(activeMediaItem.mediaId)
    }.collectAsState(initial = null)

    val positionAndDuration by binder.player.positionAndDurationState()

    val songThumbnailPx = Dimensions.thumbnails.song.px
    val collapsedArtworkModel = remember(activeMediaItem.mediaId, songThumbnailPx) {
        activeMediaItem.mediaMetadata.artworkUri.thumbnail(songThumbnailPx)
    }

    // Dynamic Spotify-style artwork-tinted capsule background
    val animatedContainerColor by animateColorAsState(
        targetValue = colorPalette.collapsedPlayerContainer,
        animationSpec = tween(durationMillis = 350),
        label = "SpotifyMiniPlayerTint"
    )

    var isPlayingState by remember(binder.player) {
        mutableStateOf(shouldBePlaying || binder.player.isPlaying || binder.player.playWhenReady)
    }

    LaunchedEffect(shouldBePlaying) {
        isPlayingState = shouldBePlaying
    }

    var previousMediaItem by remember { mutableStateOf<MediaItem?>(null) }
    var nextMediaItem by remember { mutableStateOf<MediaItem?>(null) }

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

    val capsuleShape = RoundedCornerShape(8.dp)
    val artworkShape = RoundedCornerShape(6.dp)
    val dragOffset = remember { Animatable(0f) }
    val verticalDragOffset = remember { Animatable(0f) }
    var slideDirection by remember { mutableIntStateOf(-1) }
    var skipNextTransitionAnim by remember { mutableStateOf(false) }
    var pendingSwipeReset by remember { mutableStateOf(false) }

    // Locked swipe previews so timeline updates never flash adjacent tracks mid-transition
    var dragSnapshotPrev by remember { mutableStateOf<MediaItem?>(null) }
    var dragSnapshotNext by remember { mutableStateOf<MediaItem?>(null) }
    var committedSwipeItem by remember { mutableStateOf<MediaItem?>(null) }

    var textWidthPx by remember { mutableIntStateOf(1) }
    val haptic = LocalHapticFeedback.current
    var hasVibrated by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    binder.player.DisposableListener {
        object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isPlayingState = isPlaying || binder.player.playWhenReady
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                isPlayingState = playWhenReady
            }

            override fun onMediaItemTransition(newItem: MediaItem?, reason: Int) {
                if (newItem != null) {
                    activeMediaItem = newItem
                }
                updateAdjacentMediaItems(binder.player)

                if (pendingSwipeReset) {
                    pendingSwipeReset = false
                    committedSwipeItem = null
                    dragSnapshotNext = null
                    dragSnapshotPrev = null
                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        dragOffset.snapTo(0f)
                    }
                }
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                updateAdjacentMediaItems(binder.player)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                updateAdjacentMediaItems(binder.player)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                updateAdjacentMediaItems(binder.player)
            }
        }
    }

    val isBuffering = currentPlaybackState == Player.STATE_BUFFERING ||
            (currentPlaybackState == Player.STATE_IDLE && isPlayingState)

    val displayedNextItem = if (dragOffset.value < 0f) {
        committedSwipeItem ?: dragSnapshotNext ?: nextMediaItem
    } else {
        nextMediaItem
    }

    val displayedPrevItem = if (dragOffset.value > 0f) {
        committedSwipeItem ?: dragSnapshotPrev ?: previousMediaItem
    } else {
        previousMediaItem
    }

    val currentTitle = remember(activeMediaItem.mediaId) { activeMediaItem.mediaMetadata.title?.toString() ?: "" }
    val currentArtist = remember(activeMediaItem.mediaId) { activeMediaItem.mediaMetadata.artist?.toString() ?: "" }

    val nextTitle = remember(displayedNextItem?.mediaId) { displayedNextItem?.mediaMetadata?.title?.toString() ?: "" }
    val nextArtist = remember(displayedNextItem?.mediaId) { displayedNextItem?.mediaMetadata?.artist?.toString() ?: "" }

    val prevTitle = remember(displayedPrevItem?.mediaId) { displayedPrevItem?.mediaMetadata?.title?.toString() ?: "" }
    val prevArtist = remember(displayedPrevItem?.mediaId) { displayedPrevItem?.mediaMetadata?.artist?.toString() ?: "" }

    // Safety fallback if a committed swipe cannot complete
    LaunchedEffect(pendingSwipeReset) {
        if (pendingSwipeReset) {
            delay(450L)
            if (pendingSwipeReset) {
                pendingSwipeReset = false
                committedSwipeItem = null
                dragSnapshotNext = null
                dragSnapshotPrev = null
                dragOffset.snapTo(0f)
            }
        }
    }

    val primaryTextColor = if (colorPalette.isDark) Color.White else colorPalette.text
    val secondaryTextColor = if (colorPalette.isDark) Color.White.copy(alpha = 0.72f) else colorPalette.textSecondary
    val likedTintColor = colorPalette.accent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomInset + BottomNavigationBarHeight + 8.dp)
            .padding(horizontal = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(56.dp)
                .graphicsLayer {
                    translationY = verticalDragOffset.value
                    alpha = (1f - (verticalDragOffset.value.absoluteValue / 200f)).coerceIn(0f, 1f)
                }
                .pointerInput(Unit) {
                    val velocityTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = {
                            velocityTracker.resetTracking()
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPointerInputChange(change)
                            val newOffset = (verticalDragOffset.value + dragAmount).coerceAtLeast(0f)
                            coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                verticalDragOffset.snapTo(newOffset)
                            }
                        },
                        onDragCancel = {
                            velocityTracker.resetTracking()
                            coroutineScope.launch {
                                verticalDragOffset.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f))
                            }
                        },
                        onDragEnd = {
                            val velocity = velocityTracker.calculateVelocity().y
                            velocityTracker.resetTracking()
                            val threshold = 70f
                            coroutineScope.launch {
                                if (verticalDragOffset.value >= threshold || velocity > 400f) {
                                    verticalDragOffset.animateTo(250f, tween(130))
                                    binder.stopRadio()
                                    binder.player.stop()
                                    binder.player.clearMediaItems()
                                    verticalDragOffset.snapTo(0f)
                                } else {
                                    verticalDragOffset.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f))
                                }
                            }
                        }
                    )
                }
                //.shadow(elevation = 6.dp, shape = capsuleShape, clip = false)
                .clip(capsuleShape)
                .background(animatedContainerColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onExpand
                )
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 6.dp)
            ) {
                // Spotify-style 40dp rounded-square album artwork
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(artworkShape)
                        .background(Color.Black.copy(alpha = 0.2f))
                ) {
                    AsyncImage(
                        model = collapsedArtworkModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isPlayingState || isBuffering) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (isBuffering || !isPlayingState) 0.45f else 0.35f))
                        ) {
                            MusicBars(
                                color = Color.White,
                                barWidth = 3.dp,
                                modifier = Modifier.size(16.dp),
                                isPlaying = isPlayingState && !isBuffering
                            )
                        }
                    }
                }

                // Swipable Track Title & Artist
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .weight(1f)
                        .clipToBounds()
                        .onSizeChanged { textWidthPx = it.width.coerceAtLeast(1) }
                        .pointerInput(Unit) {
                            val velocityTracker = VelocityTracker()

                            detectHorizontalDragGestures(
                                onDragStart = {
                                    if (pendingSwipeReset) return@detectHorizontalDragGestures
                                    velocityTracker.resetTracking()
                                    hasVibrated = false
                                    dragSnapshotPrev = previousMediaItem
                                    dragSnapshotNext = nextMediaItem
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (pendingSwipeReset) return@detectHorizontalDragGestures
                                    change.consume()
                                    velocityTracker.addPointerInputChange(change)
                                    val targetNext = dragSnapshotNext ?: nextMediaItem
                                    val targetPrev = dragSnapshotPrev ?: previousMediaItem
                                    val hasTarget = (dragOffset.value + dragAmount < 0f && targetNext != null) ||
                                            (dragOffset.value + dragAmount > 0f && targetPrev != null)
                                    val newOffset = dragOffset.value + if (hasTarget) dragAmount else dragAmount * 0.25f
                                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        dragOffset.snapTo(newOffset)
                                    }

                                    val threshold = textWidthPx * 0.3f
                                    if (!hasVibrated && dragOffset.value.absoluteValue >= threshold && threshold > 0f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        hasVibrated = true
                                    }
                                },
                                onDragCancel = {
                                    velocityTracker.resetTracking()
                                    dragSnapshotNext = null
                                    dragSnapshotPrev = null
                                    coroutineScope.launch {
                                        dragOffset.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f))
                                    }
                                },
                                onDragEnd = {
                                    if (pendingSwipeReset) return@detectHorizontalDragGestures
                                    val velocity = velocityTracker.calculateVelocity().x
                                    velocityTracker.resetTracking()

                                    val targetNext = dragSnapshotNext ?: nextMediaItem
                                    val targetPrev = dragSnapshotPrev ?: previousMediaItem

                                    val threshold = textWidthPx * 0.3f
                                    val isNext = (dragOffset.value <= -threshold || velocity < -500f) && targetNext != null
                                    val isPrev = (dragOffset.value >= threshold || velocity > 500f) && targetPrev != null

                                    coroutineScope.launch {
                                        if (isNext && targetNext != null) {
                                            committedSwipeItem = targetNext
                                            slideDirection = -1
                                            dragOffset.animateTo(-textWidthPx.toFloat(), tween(130))
                                            skipNextTransitionAnim = true
                                            pendingSwipeReset = true
                                            binder.player.forceSeekToNext()
                                        } else if (isPrev && targetPrev != null) {
                                            committedSwipeItem = targetPrev
                                            slideDirection = 1
                                            dragOffset.animateTo(textWidthPx.toFloat(), tween(130))
                                            skipNextTransitionAnim = true
                                            pendingSwipeReset = true
                                            if (binder.player.hasPreviousMediaItem()) {
                                                binder.player.seekToPreviousMediaItem()
                                            } else if (binder.player.mediaItemCount > 0) {
                                                binder.player.seekTo(binder.player.mediaItemCount - 1, C.TIME_UNSET)
                                            }
                                        } else {
                                            dragSnapshotNext = null
                                            dragSnapshotPrev = null
                                            dragOffset.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 400f))
                                        }
                                        hasVibrated = false
                                    }
                                }
                            )
                        }
                ) {
                    val currentOffset = dragOffset.value
                    if (currentOffset != 0f) {
                        val mainAlpha = (1f - (currentOffset.absoluteValue / textWidthPx.toFloat()) * 0.4f).coerceIn(0.6f, 1f)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    translationX = currentOffset
                                    alpha = mainAlpha
                                }
                        ) {
                            ScrollingText(
                                text = currentTitle,
                                style = typography.xs.semiBold.copy(color = primaryTextColor)
                            )
                            if (currentArtist.isNotBlank()) {
                                Text(
                                    text = currentArtist,
                                    style = typography.xs.semiBold.copy(color = secondaryTextColor),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (currentOffset < 0f && displayedNextItem != null) {
                            val adjacentAlpha = (currentOffset.absoluteValue / textWidthPx.toFloat()).coerceIn(0f, 1f)
                            Column(
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationX = textWidthPx.toFloat() + currentOffset
                                        alpha = adjacentAlpha
                                    }
                            ) {
                                ScrollingText(
                                    text = nextTitle,
                                    style = typography.xs.semiBold.copy(color = primaryTextColor)
                                )
                                if (nextArtist.isNotBlank()) {
                                    Text(
                                        text = nextArtist,
                                        style = typography.xs.semiBold.copy(color = secondaryTextColor),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (currentOffset > 0f && displayedPrevItem != null) {
                            val adjacentAlpha = (currentOffset.absoluteValue / textWidthPx.toFloat()).coerceIn(0f, 1f)
                            Column(
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationX = -textWidthPx.toFloat() + currentOffset
                                        alpha = adjacentAlpha
                                    }
                            ) {
                                ScrollingText(
                                    text = prevTitle,
                                    style = typography.xs.semiBold.copy(color = primaryTextColor)
                                )
                                if (prevArtist.isNotBlank()) {
                                    Text(
                                        text = prevArtist,
                                        style = typography.xs.semiBold.copy(color = secondaryTextColor),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        AnimatedContent(
                            targetState = activeMediaItem,
                            transitionSpec = {
                                if (skipNextTransitionAnim) {
                                    skipNextTransitionAnim = false
                                    slideDirection = -1
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else if (slideDirection < 0) {
                                    (slideInHorizontally { width -> width } + fadeIn(tween(200))) togetherWith
                                            (slideOutHorizontally { width -> -width } + fadeOut(tween(200)))
                                } else {
                                    (slideInHorizontally { width -> -width } + fadeIn(tween(200))) togetherWith
                                            (slideOutHorizontally { width -> width } + fadeOut(tween(200)))
                                }
                            },
                            label = "CollapsedPlayerTextAnimation"
                        ) { targetItem ->
                            val title = remember(targetItem.mediaId) { targetItem.mediaMetadata.title?.toString() ?: "" }
                            val artist = remember(targetItem.mediaId) { targetItem.mediaMetadata.artist?.toString() ?: "" }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ScrollingText(
                                    text = title,
                                    style = typography.xs.semiBold.copy(color = primaryTextColor)
                                )
                                if (artist.isNotBlank()) {
                                    Text(
                                        text = artist,
                                        style = typography.xs.semiBold.copy(color = secondaryTextColor),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Spotify-layout right controls: Like -> Play/Pause -> Next (no ripple, no press-in)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Like / Favorite Button
                    val isLiked = likedAt != null
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    val currentItem = activeMediaItem
                                    val newLikedAt = if (likedAt == null) System.currentTimeMillis() else null
                                    query {
                                        if (Database.like(currentItem.mediaId, newLikedAt) == 0) {
                                            Database.insert(currentItem, Song::toggleLike)
                                        }
                                    }
                                }
                            )
                    ) {
                        AnimatedContent(
                            targetState = isLiked,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.72f, animationSpec = tween(180)) + fadeIn(tween(180))) togetherWith
                                        (scaleOut(targetScale = 0.72f, animationSpec = tween(180)) + fadeOut(tween(180)))
                            },
                            label = "CollapsedLikeIconAnim"
                        ) { liked ->
                            Image(
                                painter = painterResource(if (liked) R.drawable.heart else R.drawable.heart_outline),
                                contentDescription = if (liked) "Unlike" else "Like",
                                colorFilter = ColorFilter.tint(if (liked) likedTintColor else primaryTextColor.copy(alpha = 0.85f)),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    // 2. Play / Pause Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    val currentlyPlaying = binder.player.isPlaying ||
                                            binder.player.playWhenReady ||
                                            isPlayingState
                                    if (currentlyPlaying) {
                                        isPlayingState = false
                                        binder.player.playWhenReady = false
                                        binder.player.pause()
                                    } else {
                                        isPlayingState = true
                                        if (binder.player.playbackState == Player.STATE_IDLE) {
                                            binder.player.prepare()
                                        } else if (binder.player.playbackState == Player.STATE_ENDED) {
                                            binder.player.seekToDefaultPosition()
                                        }
                                        binder.player.playWhenReady = true
                                        binder.player.play()
                                    }
                                }
                            )
                    ) {
                        AnimatedContent(
                            targetState = isPlayingState,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.72f, animationSpec = tween(180)) + fadeIn(tween(180))) togetherWith
                                        (scaleOut(targetScale = 0.72f, animationSpec = tween(180)) + fadeOut(tween(180)))
                            },
                            label = "CollapsedPlayPauseIconAnim"
                        ) { playing ->
                            Image(
                                painter = painterResource(if (playing) R.drawable.pause else R.drawable.play),
                                contentDescription = if (playing) "Pause" else "Play",
                                colorFilter = ColorFilter.tint(primaryTextColor),
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }

                    // 3. Next Track Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (nextMediaItem != null || binder.player.hasNextMediaItem()) {
                                        slideDirection = -1
                                        binder.player.forceSeekToNext()
                                    }
                                }
                            )
                    ) {
                        Image(
                            painter = painterResource(R.drawable.play_skip_forward),
                            contentDescription = "Next track",
                            colorFilter = ColorFilter.tint(
                                if (nextMediaItem != null || binder.player.hasNextMediaItem()) {
                                    primaryTextColor
                                } else {
                                    primaryTextColor.copy(alpha = 0.4f)
                                }
                            ),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Flush edge-to-edge bottom progress line clipped by capsuleShape
            val seekBarColor = if (colorPalette.isDark) Color.White else colorPalette.text
            val seekBarBackgroundColor = if (colorPalette.isDark) Color.White.copy(alpha = 0.24f) else colorPalette.text.copy(alpha = 0.24f)

            CollapsedSeekBar(
                position = positionAndDuration.first,
                duration = positionAndDuration.second,
                color = seekBarColor,
                backgroundColor = seekBarBackgroundColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CollapsedSeekBar(
    position: Long,
    duration: Long,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    val hasValidDuration = duration != C.TIME_UNSET && duration > 0L
    val targetProgress = if (hasValidDuration) {
        (position.coerceIn(0L, duration).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 250, easing = LinearEasing),
        label = "CollapsedSeekBarProgress"
    )

    Box(
        modifier = modifier
            .height(2.dp)
            .drawBehind {
                val strokeWidth = size.height
                val centerY = size.height / 2f
                val progressWidth = size.width * animatedProgress

                drawLine(
                    color = backgroundColor,
                    start = Offset(x = 0f, y = centerY),
                    end = Offset(x = size.width, y = centerY),
                    strokeWidth = strokeWidth
                )

                if (progressWidth > 0f) {
                    drawLine(
                        color = color,
                        start = Offset(x = 0f, y = centerY),
                        end = Offset(x = progressWidth, y = centerY),
                        strokeWidth = strokeWidth
                    )
                }
            }
    )
}