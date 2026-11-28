package com.nanerbs25.vimusicrevamped.ui.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.with
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import com.valentinilk.shimmer.shimmer
import it.vfsfitvnm.compose.persist.PersistMapCleanup
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.compose.reordering.ReorderingLazyColumn
import it.vfsfitvnm.compose.reordering.draggedItem
import it.vfsfitvnm.compose.reordering.rememberReorderingState
import it.vfsfitvnm.compose.reordering.reorder
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.nextPage
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.components.BottomSheet
import com.nanerbs25.vimusicrevamped.ui.components.BottomSheetState
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.MusicBars
import com.nanerbs25.vimusicrevamped.ui.components.themed.BaseMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.QueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.items.SongItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.onOverlay
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.addNext
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.enqueue
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.queueLoopEnabledKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import com.nanerbs25.vimusicrevamped.utils.shuffleQueue
import com.nanerbs25.vimusicrevamped.utils.smoothScrollToTop
import com.nanerbs25.vimusicrevamped.utils.windows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun Queue(
    backgroundColorProvider: () -> Color,
    layoutState: BottomSheetState,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val (colorPalette, typography) = LocalAppearance.current
    val thumbnailShape = LocalAppearance.current.thumbnailShape

    val windowInsets = WindowInsets.systemBars

    val horizontalBottomPaddingValues = windowInsets
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom).asPaddingValues()

    var suggestions by persist<List<Innertube.SongItem>?>(tag = "queue/suggestions")
    var showSuggestions by remember { mutableStateOf(false) }
    var shuffleRevision by remember { mutableStateOf(0) }

    PersistMapCleanup(tagPrefix = "queue/suggestions")

    BottomSheet(
        state = layoutState,
        modifier = modifier,
        collapsedContent = {
            Box(
                modifier = Modifier
                    .drawBehind { drawRect(backgroundColorProvider()) }
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(colorPalette.background2)
                    .padding(horizontal = 16.dp)
                    .padding(horizontalBottomPaddingValues)
                    .padding(bottom = 6.dp)
            ) {
                // Pill handle on top center
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .background(colorPalette.textDisabled.copy(alpha = 0.4f), CircleShape)
                )

                // M3 Split/Connected Button Group for Collapsed Header
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 4.dp, bottomEnd = 4.dp))
                            .background(colorPalette.background1)
                            .clickable {
                                showSuggestions = true
                                layoutState.expandSoft()
                            }
                            .padding(vertical = 4.dp, horizontal = 10.dp)
                    ) {
                        BasicText(
                            text = "Suggested songs",
                            style = typography.xs.semiBold.color(colorPalette.text),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 24.dp, bottomEnd = 24.dp))
                            .background(colorPalette.background1)
                            .clickable {
                                showSuggestions = false
                                layoutState.expandSoft()
                            }
                            .padding(vertical = 4.dp, horizontal = 10.dp)
                    ) {
                        BasicText(
                            text = "Queue",
                            style = typography.xs.semiBold.color(colorPalette.text),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) {
        val binder = LocalPlayerServiceBinder.current

        binder?.player ?: return@BottomSheet

        val player = binder.player

        var queueLoopEnabled by rememberPreference(queueLoopEnabledKey, defaultValue = true)

        val menuState = LocalMenuState.current

        val thumbnailSizeDp = Dimensions.thumbnails.song
        val thumbnailSizePx = thumbnailSizeDp.px

        var mediaItemIndex by remember {
            mutableStateOf(if (player.mediaItemCount == 0) -1 else player.currentMediaItemIndex)
        }

        var windows by remember {
            mutableStateOf(player.currentTimeline.windows)
        }

        var shouldBePlaying by remember {
            mutableStateOf(binder.player.shouldBePlaying)
        }

        val visibleSuggestions by remember(suggestions, windows) {
            derivedStateOf {
                suggestions
                    .orEmpty()
                    .filter { songItem -> windows.none { window -> window.mediaItem.mediaId == songItem.info?.endpoint?.videoId } }
            }
        }

        player.DisposableListener {
            object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    mediaItemIndex =
                        if (player.mediaItemCount == 0) -1 else player.currentMediaItemIndex
                }

                override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                    windows = timeline.windows
                    mediaItemIndex =
                        if (player.mediaItemCount == 0) -1 else player.currentMediaItemIndex
                }

                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    shouldBePlaying = binder.player.shouldBePlaying
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    shouldBePlaying = binder.player.shouldBePlaying
                }
            }
        }

        LaunchedEffect(mediaItemIndex) {
            if (mediaItemIndex >= 0 && mediaItemIndex < windows.size) {
                withContext(Dispatchers.IO) {
                    suggestions = runCatching {
                        Innertube.nextPage(
                            videoId = windows[mediaItemIndex].mediaItem.mediaId
                        )?.getOrNull()?.itemsPage?.items
                    }.getOrNull()
                }
            }
        }

        val reorderingKey = remember(windows) { windows.map { it.uid } }
        val reorderingState = rememberReorderingState(
            lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = mediaItemIndex),
            key = reorderingKey,
            onDragEnd = { from, to ->
                player.moveMediaItem(from, to)
                mediaItemIndex = player.currentMediaItemIndex
            },
            extraItemCount = 0
        )

        val rippleIndication = rememberRipple(bounded = false)

        val musicBarsTransition = updateTransition(targetState = mediaItemIndex, label = "")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colorPalette.background2)
                .padding(
                    windowInsets
                        .only(WindowInsetsSides.Top)
                        .asPaddingValues()
                )
        ) {
            androidx.compose.material3.Surface(
                color = colorPalette.background1,
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    androidx.compose.material3.Surface(
                        onClick = { showSuggestions = true },
                        color = if (showSuggestions) colorPalette.accent.copy(alpha = 0.25f) else Color.Transparent,
                        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            androidx.compose.material3.Text(
                                text = "Suggested songs",
                                style = if (showSuggestions) androidx.compose.material3.MaterialTheme.typography.titleSmall else androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                color = if (showSuggestions) colorPalette.text else colorPalette.textSecondary
                            )
                        }
                    }

                    androidx.compose.material3.Surface(
                        onClick = { showSuggestions = false },
                        color = if (!showSuggestions) colorPalette.accent.copy(alpha = 0.25f) else Color.Transparent,
                        shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 24.dp, bottomEnd = 24.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            androidx.compose.material3.Text(
                                text = "Queue",
                                style = if (!showSuggestions) androidx.compose.material3.MaterialTheme.typography.titleSmall else androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                color = if (!showSuggestions) colorPalette.text else colorPalette.textSecondary
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .background(colorPalette.background2)
                    .weight(1f)
            ) {
                AnimatedContent(
                    targetState = showSuggestions,
                    transitionSpec = {
                        val slideDirection = if (targetState) AnimatedContentScope.SlideDirection.Left else AnimatedContentScope.SlideDirection.Right
                        slideIntoContainer(slideDirection) + fadeIn() with slideOutOfContainer(slideDirection) + fadeOut()
                    },
                    modifier = Modifier.fillMaxSize()
                ) { suggesting ->
                    if (suggesting) {
                        LazyColumn(
                            contentPadding = windowInsets
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .nestedScroll(layoutState.preUpPostDownNestedScrollConnection)
                                .fillMaxSize()
                        ) {
                            itemsIndexed(visibleSuggestions) { index, songItem ->
                                androidx.compose.material3.Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colorPalette.background1,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 2.dp)
                                        .fillMaxWidth()
                                ) {
                                    SongItem(
                                        song = songItem.asMediaItem,
                                        thumbnailSizeDp = thumbnailSizeDp,
                                        thumbnailSizePx = thumbnailSizePx,
                                        modifier = Modifier.clickable {
                                            menuState.display {
                                                BaseMediaItemMenu(
                                                    onDismiss = { menuState.hide() },
                                                    mediaItem = songItem.asMediaItem,
                                                    onEnqueue = { binder.player.enqueue(songItem.asMediaItem) },
                                                    onPlayNext = { binder.player.addNext(songItem.asMediaItem) }
                                                )
                                            }
                                        },
                                        trailingContent = {
                                            // M3 Native Buttons for Suggestions (Next + Queue)
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            ) {
                                                androidx.compose.material3.FilledTonalButton(
                                                    onClick = { binder.player.addNext(songItem.asMediaItem) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    androidx.compose.material3.Text(
                                                        text = "Next",
                                                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                                                    )
                                                }

                                                androidx.compose.material3.Button(
                                                    onClick = { binder.player.enqueue(songItem.asMediaItem) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    androidx.compose.material3.Text(
                                                        text = "Queue",
                                                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            if (binder.isLoadingRadio || suggestions == null) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .shimmer()
                                    ) {
                                        repeat(3) { index ->
                                            SongItemPlaceholder(
                                                thumbnailSizeDp = thumbnailSizeDp,
                                                modifier = Modifier
                                                    .alpha(1f - index * 0.125f)
                                                    .fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        AnimatedContent(
                            targetState = shuffleRevision,
                            transitionSpec = { fadeIn(tween(300)) with fadeOut(tween(300)) },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            ReorderingLazyColumn(
                                reorderingState = reorderingState,
                                contentPadding = windowInsets
                                    .only(WindowInsetsSides.Horizontal)
                                    .asPaddingValues(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .nestedScroll(layoutState.preUpPostDownNestedScrollConnection)
                                    .fillMaxSize()

                            ) {
                                itemsIndexed(
                                    items = windows,
                                    key = { _, window -> window.uid.hashCode() }
                                ) { index, window ->
                                    val cardShape = RoundedCornerShape(16.dp)
                                    val isPlayingThisMediaItem = mediaItemIndex == index

                                    androidx.compose.material3.Surface(
                                        shape = cardShape,
                                        color = if (isPlayingThisMediaItem) {
                                            androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            colorPalette.background1
                                        },
                                        tonalElevation = if (isPlayingThisMediaItem) 4.dp else 1.dp,
                                        modifier = Modifier
                                            .draggedItem(
                                                reorderingState = reorderingState,
                                                index = index
                                            )
                                            .padding(horizontal = 16.dp, vertical = 2.dp)
                                            .fillMaxWidth()
                                    ) {
                                        SongItem(
                                            song = window.mediaItem,
                                            thumbnailSizePx = thumbnailSizePx,
                                            thumbnailSizeDp = thumbnailSizeDp,
                                            onThumbnailContent = {
                                                musicBarsTransition.AnimatedVisibility(
                                                    visible = { it == index },
                                                    enter = fadeIn(tween(800)),
                                                    exit = fadeOut(tween(800)),
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .background(
                                                                color = Color.Black.copy(alpha = 0.25f),
                                                                shape = thumbnailShape
                                                            )
                                                            .size(Dimensions.thumbnails.song)
                                                    ) {
                                                        if (shouldBePlaying) {
                                                            MusicBars(
                                                                color = colorPalette.onOverlay,
                                                                modifier = Modifier
                                                                    .height(24.dp)
                                                            )
                                                        } else {
                                                            Image(
                                                                painter = painterResource(R.drawable.play),
                                                                contentDescription = null,
                                                                colorFilter = ColorFilter.tint(colorPalette.onOverlay),
                                                                modifier = Modifier
                                                                    .size(24.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                            trailingContent = {
                                                // Sleek M3 Reorder Drag Handle
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .padding(horizontal = 8.dp)
                                                        .reorder(
                                                            reorderingState = reorderingState,
                                                            index = index
                                                        )
                                                        .size(36.dp)
                                                ) {
                                                    Image(
                                                        painter = painterResource(R.drawable.reorder),
                                                        contentDescription = null,
                                                        colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            },
                                            modifier = Modifier.combinedClickable(
                                                onLongClick = {
                                                    menuState.display {
                                                        QueuedMediaItemMenu(
                                                            mediaItem = window.mediaItem,
                                                            indexInQueue = if (isPlayingThisMediaItem) null else index,
                                                            onDismiss = menuState::hide
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    if (isPlayingThisMediaItem) {
                                                        if (shouldBePlaying) {
                                                            player.pause()
                                                        } else {
                                                            player.play()
                                                        }
                                                    } else {
                                                        player.seekToDefaultPosition(index)
                                                        player.playWhenReady = true
                                                    }
                                                }
                                            )
                                        )
                                    }
                                }

                                if (binder.isLoadingRadio || suggestions == null) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .shimmer()
                                        ) {
                                            repeat(3) { index ->
                                                SongItemPlaceholder(
                                                    thumbnailSizeDp = thumbnailSizeDp,
                                                    modifier = Modifier
                                                        .alpha(1f - index * 0.125f)
                                                        .fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FloatingActionsContainerWithScrollToTop(
                    lazyListState = reorderingState.lazyListState,
                    iconId = R.drawable.shuffle,
                    visible = !reorderingState.isDragging && !showSuggestions,
                    windowInsets = windowInsets.only(WindowInsetsSides.Horizontal),
                    onClick = {
                        reorderingState.coroutineScope.launch {
                            reorderingState.lazyListState.smoothScrollToTop()
                        }.invokeOnCompletion {
                            player.shuffleQueue()
                            shuffleRevision++
                        }
                    }
                )
            }


            Box(
                modifier = Modifier
                    .background(colorPalette.background2)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(horizontalBottomPaddingValues)
            ) {
                androidx.compose.material3.Surface(
                    color = colorPalette.background1,
                    shape = RoundedCornerShape(24.dp),
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = layoutState::collapseSoft)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        androidx.compose.material3.Text(
                            text = "${windows.size} songs",
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge
                        )

                        Image(
                            painter = painterResource(R.drawable.chevron_down),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colorPalette.text),
                            modifier = Modifier.size(20.dp)
                        )

                        androidx.compose.material3.FilterChip(
                            selected = queueLoopEnabled,
                            onClick = { queueLoopEnabled = !queueLoopEnabled },
                            label = {
                                androidx.compose.material3.Text("Loop ${if (queueLoopEnabled) "on" else "off"}")
                            }
                        )
                    }
                }
            }
        }
    }
}
