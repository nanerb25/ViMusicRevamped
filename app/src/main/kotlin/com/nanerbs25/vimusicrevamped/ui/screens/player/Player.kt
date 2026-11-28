package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.zIndex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import coil.compose.AsyncImage
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.compose.routing.OnGlobalRoute
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.service.PlayerService
import com.nanerbs25.vimusicrevamped.ui.components.BottomSheet
import com.nanerbs25.vimusicrevamped.ui.components.BottomSheetState
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.themed.BaseMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.IconButton
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.collapsedPlayerProgressBar
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.forceSeekToNext
import com.nanerbs25.vimusicrevamped.utils.forceSeekToPrevious
import com.nanerbs25.vimusicrevamped.utils.isLandscape
import com.nanerbs25.vimusicrevamped.utils.isVideoPlaybackExtraKey
import com.nanerbs25.vimusicrevamped.utils.thumbnailAspectRatioExtraKey
import com.nanerbs25.vimusicrevamped.utils.positionAndDurationState
import com.nanerbs25.vimusicrevamped.utils.seamlessPlay
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import com.nanerbs25.vimusicrevamped.utils.suggestedMediaItemExtraKey
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import com.nanerbs25.vimusicrevamped.utils.toast
import kotlin.math.absoluteValue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun Player(
    layoutState: BottomSheetState,
    queueLayoutState: BottomSheetState,
    bottomNavigationHeight: Dp = 64.dp,
    navigationVisibleFraction: Float = 1f,
    navigationVisibleFractionProvider: (() -> Float)? = null,
    modifier: Modifier = Modifier
) {
    val fractionProvider = navigationVisibleFractionProvider ?: { navigationVisibleFraction }

    val menuState = LocalMenuState.current
    val (colorPalette, typography) = LocalAppearance.current
    val thumbnailShape = LocalAppearance.current.thumbnailShape
    val playerThumbnailShape = LocalAppearance.current.playerThumbnailShape
    val binder = LocalPlayerServiceBinder.current
    val isTabletLandscape = LocalConfiguration.current.smallestScreenWidthDp >= 600 && isLandscape

    binder?.player ?: return

    LaunchedEffect(layoutState.isExpanded) {
        if (!queueLayoutState.isCollapsed) {
            queueLayoutState.collapseSoft()
        }
    }

    var nullableMediaItem by remember {
        mutableStateOf(binder.player.currentMediaItem, neverEqualPolicy())
    }
    var timelineVersion by remember { mutableStateOf(0) }
    var suppressNextThumbnailTransition by remember { mutableStateOf(false) }
    var pendingSwipeOffsetReset by remember { mutableStateOf(false) }
    var swipeNavigationGeneration by remember { mutableStateOf(0) }
    var noAnimatedThumbnailMediaId by remember { mutableStateOf<String?>(null) }

    var shouldBePlaying by remember {
        mutableStateOf(binder.player.shouldBePlaying)
    }
    var currentPlaybackState by remember {
        mutableStateOf(binder.player.playbackState)
    }

    val artworkOffset = remember { Animatable(0f) }
    val artworkAnimationScope = rememberCoroutineScope()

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
                timelineVersion++
                if (pendingSwipeOffsetReset) {
                    pendingSwipeOffsetReset = false
                    artworkAnimationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        artworkOffset.snapTo(0f)
                    }
                }
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                timelineVersion++
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                timelineVersion++
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                timelineVersion++
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
                currentPlaybackState = playbackState
            }
        }
    }

    val mediaItem = nullableMediaItem ?: return
    val positionAndDuration by binder.player.positionAndDurationState()
    val windowInsets = WindowInsets.systemBars
    val horizontalBottomPaddingValues = windowInsets
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom).asPaddingValues()

    OnGlobalRoute {
        layoutState.collapseSoft()
    }

    BottomSheet(
        state = layoutState,
        modifier = modifier,
        onDismiss = {
            binder.stopRadio()
            binder.player.clearMediaItems()
        },
        collapsedContent = {
            Box(
                modifier = Modifier
                    .background(colorPalette.background1)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .fillMaxSize()
                    .padding(horizontalBottomPaddingValues)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(Dimensions.collapsedPlayer)
                        .fillMaxWidth()
                ) {
                    Spacer(
                        modifier = Modifier
                            .width(2.dp)
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(Dimensions.collapsedPlayer)
                            .padding(start = 16.dp)
                    ){
                        AsyncImage(
                            model = mediaItem.mediaMetadata.artworkUri.thumbnail(Dimensions.thumbnails.song.px),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .clip(thumbnailShape)
                                .size(48.dp)
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .height(Dimensions.collapsedPlayer)
                            .weight(1f)
                    ) {
                        BasicText(
                            text = mediaItem.mediaMetadata.title?.toString() ?: "",
                            style = typography.xs.semiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                        )
                        BasicText(
                            text = mediaItem.mediaMetadata.artist?.toString() ?: "",
                            style = typography.xs.semiBold.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                        )
                    }

                    Spacer(
                        modifier = Modifier
                            .width(2.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(Dimensions.collapsedPlayer)
                            .padding(end = 16.dp)
                    ) {
                        IconButton(
                            icon = if (shouldBePlaying) R.drawable.pause else R.drawable.play,
                            color = colorPalette.text,
                            onClick = {
                                if (shouldBePlaying) {
                                    binder.player.pause()
                                } else {
                                    if (binder.player.playbackState == Player.STATE_IDLE) {
                                        binder.player.prepare()
                                    }
                                    binder.player.play()
                                }
                            },
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .size(20.dp)
                        )

                        IconButton(
                            icon = R.drawable.play_skip_back,
                            color = colorPalette.text,
                            onClick = binder.player::forceSeekToPrevious,
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .size(20.dp)
                        )

                        IconButton(
                            icon = R.drawable.play_skip_forward,
                            color = colorPalette.text,
                            onClick = binder.player::forceSeekToNext,
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .size(20.dp)
                        )
                    }
                }

                // Floating handle pill at top center with zero layout impact (zIndex 10f)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 5.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .background(colorPalette.textDisabled.copy(alpha = 0.5f), CircleShape)
                        .zIndex(10f)
                )

                CollapsedSeekBar(
                    position = positionAndDuration.first,
                    duration = positionAndDuration.second,
                    color = colorPalette.collapsedPlayerProgressBar,
                    backgroundColor = colorPalette.collapsedPlayerProgressBar.copy(alpha = 0.22f),
                    modifier = Modifier
                        .align(
                            if (isTabletLandscape) Alignment.TopCenter else Alignment.BottomCenter
                        )
                        .fillMaxWidth()
                        .then(
                            if (isTabletLandscape) Modifier
                            else Modifier.padding(
                                bottom = bottomNavigationHeight *
                                    fractionProvider().coerceIn(0f, 1f)
                            )
                        )
                )
            }
        }
    ) {
        var isShowingLyrics by rememberSaveable {
            mutableStateOf(false)
        }

        var isShowingStatsForNerds by rememberSaveable {
            mutableStateOf(false)
        }

        val containerModifier = Modifier
            .background(colorPalette.background1)
            .padding(
                windowInsets
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    .asPaddingValues()
            )
            .padding(
                bottom = horizontalBottomPaddingValues.calculateBottomPadding() +
                    bottomNavigationHeight * fractionProvider().coerceIn(0f, 1f)
            )

        val isSuggestedPlayback = mediaItem.mediaMetadata.extras?.let { extras ->
            extras.getBoolean(suggestedMediaItemExtraKey) &&
                !extras.getBoolean("isFromPersistentQueue")
        } == true
        val isVideoPlayback = mediaItem.mediaMetadata.extras
            ?.getBoolean(isVideoPlaybackExtraKey) == true
        val thumbnailAspectRatio = mediaItem.mediaMetadata.extras
            ?.getFloat(thumbnailAspectRatioExtraKey, 1f)
            ?.takeIf { it.isFinite() && it > 0f }
            ?.coerceIn(0.5f, 2.5f)
            ?: 1f

        val previousMediaItem = remember(mediaItem.mediaId, timelineVersion) {
            val count = binder.player.mediaItemCount
            if (count <= 1) {
                null
            } else {
                val index = if (binder.player.hasPreviousMediaItem()) {
                    binder.player.previousMediaItemIndex
                } else {
                    count - 1
                }
                if (index in 0 until count) binder.player.getMediaItemAt(index) else null
            }
        }
        val nextMediaItem = remember(mediaItem.mediaId, timelineVersion) {
            val count = binder.player.mediaItemCount
            if (count <= 1) {
                null
            } else {
                val index = if (binder.player.hasNextMediaItem()) {
                    binder.player.nextMediaItemIndex
                } else {
                    0
                }
                if (index in 0 until count) binder.player.getMediaItemAt(index) else null
            }
        }

        val currentPreviousMediaItem by rememberUpdatedState(previousMediaItem)
        val currentNextMediaItem by rememberUpdatedState(nextMediaItem)

        val previewThumbnailSizePx = (Dimensions.thumbnails.player.song - 64.dp).px
        val artworkWidthPx = remember { mutableStateOf(1) }
        val swipeStepHolder = remember {
            object {
                var prevStepPx = 1f
                var nextStepPx = 1f
            }
        }
        val density = LocalDensity.current
        val swipeThresholdPx = with(density) { 72.dp.toPx() }
        val adjacentGapPx = with(density) { 8.dp.toPx() }
        val artworkSwipeModifier = Modifier
            .onSizeChanged { artworkWidthPx.value = it.width }
            .pointerInput(mediaItem.mediaId, swipeThresholdPx) {
                var dragOffset = 0f
                coroutineScope {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            pendingSwipeOffsetReset = false
                            dragOffset = artworkOffset.value
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val hasTarget = (dragOffset + dragAmount) < 0f && currentNextMediaItem != null ||
                                (dragOffset + dragAmount) > 0f && currentPreviousMediaItem != null
                            dragOffset += if (hasTarget) dragAmount else dragAmount * 0.25f
                            launch { artworkOffset.snapTo(dragOffset) }
                        },
                        onDragCancel = {
                            launch { artworkOffset.animateTo(0f, spring()) }
                        },
                        onDragEnd = {
                            val direction = when {
                                currentNextMediaItem != null && dragOffset <= -swipeThresholdPx -> -1
                                currentPreviousMediaItem != null && dragOffset >= swipeThresholdPx -> 1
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
                                    }.coerceAtLeast(swipeThresholdPx)
                                    val exitOffset = if (direction < 0) -targetStep else targetStep
                                    artworkOffset.animateTo(exitOffset, tween(180))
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
                                        kotlinx.coroutines.delay(500)
                                        if (swipeNavigationGeneration == transitionGeneration && pendingSwipeOffsetReset) {
                                            pendingSwipeOffsetReset = false
                                            artworkOffset.snapTo(0f)
                                        }
                                    }
                                    artworkAnimationScope.launch {
                                        kotlinx.coroutines.delay(1_000)
                                        if (swipeNavigationGeneration == transitionGeneration) {
                                            suppressNextThumbnailTransition = false
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
            .graphicsLayer {
                val step = if (artworkOffset.value < 0f) {
                    swipeStepHolder.nextStepPx
                } else {
                    swipeStepHolder.prevStepPx
                }.coerceAtLeast(artworkWidthPx.value.toFloat().coerceAtLeast(1f))
                val shrink = (artworkOffset.value.absoluteValue / step).coerceIn(0f, 1f)
                translationX = artworkOffset.value
                scaleX = 1f - shrink * 0.14f
                scaleY = 1f - shrink * 0.14f
            }

        val thumbnailContent: @Composable (modifier: Modifier) -> Unit = { modifier ->
            val swipeableModifier = modifier.then(artworkSwipeModifier)
            if (isVideoPlayback) {
                DisposableEffect(binder.player) {
                    onDispose { binder.player.clearVideoSurface() }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = swipeableModifier
                        .clip(playerThumbnailShape)
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { context ->
                            TextureView(context).also(binder.player::setVideoTextureView)
                        },
                        update = binder.player::setVideoTextureView,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (currentPlaybackState == Player.STATE_BUFFERING ||
                        currentPlaybackState == Player.STATE_IDLE && shouldBePlaying
                    ) {
                        VideoLoadingIndicator(color = colorPalette.accent)
                    }
                }
            } else {
                Thumbnail(
                    isShowingLyrics = isShowingLyrics,
                    onShowLyrics = { isShowingLyrics = it },
                    isShowingStatsForNerds = isShowingStatsForNerds,
                    onShowStatsForNerds = { isShowingStatsForNerds = it },
                    skipTransitionForMediaId = noAnimatedThumbnailMediaId,
                    shape = playerThumbnailShape,
                    modifier = modifier
                        .then(artworkSwipeModifier)
                        .nestedScroll(layoutState.preUpPostDownNestedScrollConnection)
                )
            }
        }

        val controlsContent: @Composable (modifier: Modifier) -> Unit = { modifier ->
            Controls(
                mediaId = mediaItem.mediaId,
                title = mediaItem.mediaMetadata.title?.toString(),
                artist = mediaItem.mediaMetadata.artist?.toString(),
                artistId = mediaItem.mediaMetadata.extras
                    ?.getStringArrayList("artistIds")?.firstOrNull(),
                onShowLyrics = { isShowingLyrics = !isShowingLyrics },
                shouldBePlaying = shouldBePlaying,
                position = positionAndDuration.first,
                duration = positionAndDuration.second,
                modifier = modifier,
                showRecommendedLabel = isLandscape && isSuggestedPlayback
            )
        }

        val artworkCarouselContent: @Composable (
            containerWidth: Dp,
            containerHeight: Dp,
            horizontalMargin: Dp
        ) -> Unit = { containerWidth, containerHeight, horizontalMargin ->
            val adaptiveMargin = maxOf(horizontalMargin, containerWidth * 0.08f)
            val availableWidth = (containerWidth - adaptiveMargin).coerceAtLeast(1.dp)
            val maxHeightAllowed = containerHeight * 0.92f
            val artworkHeight = minOf(maxHeightAllowed, availableWidth / thumbnailAspectRatio)
                .coerceAtLeast(1.dp)
            val artworkWidth = (artworkHeight * thumbnailAspectRatio).coerceAtMost(availableWidth)

            fun adjacentSizeFor(item: MediaItem?): Pair<Dp, Dp> {
                val ratio = item?.mediaMetadata?.extras
                    ?.getFloat(thumbnailAspectRatioExtraKey, 1f)
                    ?.takeIf { it.isFinite() && it > 0f }
                    ?.coerceIn(0.5f, 2.5f)
                    ?: 1f
                val h = minOf(maxHeightAllowed, availableWidth / ratio).coerceAtLeast(1.dp)
                val w = (h * ratio).coerceAtMost(availableWidth)
                return w to h
            }

            val (prevWidth, prevHeight) = adjacentSizeFor(previousMediaItem)
            val (nextWidth, nextHeight) = adjacentSizeFor(nextMediaItem)

            val containerWidthPx = with(density) { containerWidth.toPx() }
            val artworkWidthMaxPx = with(density) { artworkWidth.toPx() }
            val prevWidthPx = with(density) { prevWidth.toPx() }
            val nextWidthPx = with(density) { nextWidth.toPx() }

            val prevStepPx = (containerWidthPx + maxOf(artworkWidthMaxPx, prevWidthPx)) / 2f + adjacentGapPx
            val nextStepPx = (containerWidthPx + maxOf(artworkWidthMaxPx, nextWidthPx)) / 2f + adjacentGapPx
            swipeStepHolder.prevStepPx = prevStepPx
            swipeStepHolder.nextStepPx = nextStepPx

            if (previousMediaItem != null) {
                AsyncImage(
                    model = previousMediaItem.mediaMetadata.artworkUri.thumbnail(previewThumbnailSizePx),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(prevWidth, prevHeight)
                        .graphicsLayer {
                            val offset = artworkOffset.value
                            val progress = (offset / prevStepPx).coerceIn(0f, 1f)
                            translationX = -prevStepPx + offset
                            val scale = 0.86f + progress * 0.14f
                            scaleX = scale
                            scaleY = scale
                            alpha = if (offset > 0f) 1f else 0f
                        }
                        .clip(playerThumbnailShape)
                )
            }

            if (nextMediaItem != null) {
                AsyncImage(
                    model = nextMediaItem.mediaMetadata.artworkUri.thumbnail(previewThumbnailSizePx),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(nextWidth, nextHeight)
                        .graphicsLayer {
                            val offset = artworkOffset.value
                            val progress = (-offset / nextStepPx).coerceIn(0f, 1f)
                            translationX = nextStepPx + offset
                            val scale = 0.86f + progress * 0.14f
                            scaleX = scale
                            scaleY = scale
                            alpha = if (offset < 0f) 1f else 0f
                        }
                        .clip(playerThumbnailShape)
                )
            }

            thumbnailContent(Modifier.size(artworkWidth, artworkHeight))
        }

        if (isLandscape) {
            Box(
                modifier = containerModifier.fillMaxSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxSize()
                ) {
                    BoxWithConstraints(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .padding(start = 36.dp, top = 12.dp, bottom = 12.dp)
                            .clipToBounds()
                    ) {
                        artworkCarouselContent(maxWidth, maxHeight, 24.dp)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp)
                    ) {
                        controlsContent(Modifier.weight(1f).fillMaxWidth())
                        Spacer(modifier = Modifier.height(18.dp))
                    }
                }

                IconButton(
                    icon = R.drawable.chevron_down,
                    color = colorPalette.text,
                    onClick = { layoutState.collapseSoft() },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 8.dp)
                        .padding(8.dp)
                        .size(20.dp)
                )

                IconButton(
                    icon = R.drawable.ellipsis_horizontal,
                    color = colorPalette.text,
                    onClick = {
                        menuState.display {
                            PlayerMenu(
                                onDismiss = menuState::hide,
                                mediaItem = mediaItem,
                                binder = binder
                            )
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 12.dp, top = 8.dp)
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
        } else {
            Column(
                modifier = containerModifier
                    .fillMaxSize()
                    .padding(top = 0.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    if (isSuggestedPlayback) {
                        BasicText(
                            text = "Recommended For You",
                            style = typography.s.semiBold.copy(textAlign = TextAlign.Center),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 64.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp)
                    ) {
                        IconButton(
                            icon = R.drawable.chevron_down,
                            color = colorPalette.text,
                            onClick = { layoutState.collapseSoft() },
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )

                        IconButton(
                            icon = R.drawable.ellipsis_horizontal,
                            color = colorPalette.text,
                            onClick = {
                                menuState.display {
                                    PlayerMenu(
                                        onDismiss = menuState::hide,
                                        mediaItem = mediaItem,
                                        binder = binder
                                    )
                                }
                            },
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                }

                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxWidth()
                        .padding(vertical = 0.dp)
                        .clipToBounds()
                ) {
                    artworkCarouselContent(maxWidth, maxHeight, 24.dp)
                }

                controlsContent(Modifier.weight(1f).fillMaxWidth().padding(top = 2.dp, bottom = 4.dp))
            }
        }

        Queue(
            layoutState = queueLayoutState,
            content = {},
            backgroundColorProvider = { colorPalette.background2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = bottomNavigationHeight * fractionProvider().coerceIn(0f, 1f)
                )
        )
    }
}

@Composable
private fun VideoLoadingIndicator(color: Color) {
    val transition = rememberInfiniteTransition()
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing)
        )
    )

    Canvas(Modifier.size(36.dp)) {
        val diameter = size.minDimension * 0.78f
        val topLeft = Offset(
            x = (size.width - diameter) / 2f,
            y = (size.height - diameter) / 2f
        )
        drawArc(
            color = color,
            startAngle = rotation,
            sweepAngle = 275f,
            useCenter = false,
            topLeft = topLeft,
            size = Size(diameter, diameter),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}


@ExperimentalAnimationApi
@Composable
private fun PlayerMenu(
    binder: PlayerService.Binder,
    mediaItem: MediaItem,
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
            } catch (e: ActivityNotFoundException) {
                context.toast("Couldn't find an application to equalize audio")
            }
        },
        onShowSleepTimer = {},
        onDismiss = onDismiss
    )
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
    val progress = if (hasValidDuration) {
        (position.coerceIn(0L, duration).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .height(3.dp)
            .drawBehind {
                val strokeWidth = 2.dp.toPx()
                val centerY = size.height / 2f
                val progressWidth = size.width * progress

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
