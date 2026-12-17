@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "TYPEALIAS_EXPANSION_DEPRECATION", "UnstableApiUsage")
@file:OptIn(UnstableApi::class)

package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.annotation.SuppressLint
import androidx.media3.common.util.UnstableApi
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.datasource.cache.CacheSpan
import androidx.media3.datasource.cache.ContentMetadata
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.Playlist
import com.nanerbs25.vimusicrevamped.models.SongPlaylistMap
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.transaction
import com.nanerbs25.vimusicrevamped.ui.components.BottomSheet
import com.nanerbs25.vimusicrevamped.ui.components.BottomSheetState
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.MusicBars
import com.nanerbs25.vimusicrevamped.ui.components.themed.BaseMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.DefaultDialog
import com.nanerbs25.vimusicrevamped.ui.components.themed.DialogTextButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.QueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.items.SongItemPlaceholder
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.nanerbs25.vimusicrevamped.utils.formatAsDuration
import com.nanerbs25.vimusicrevamped.utils.toast
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.playerBackgroundTint
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.onOverlay
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.addNext
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.enqueue
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.playingFromNameExtraKey
import com.nanerbs25.vimusicrevamped.utils.playingFromTypeExtraKey
import com.nanerbs25.vimusicrevamped.utils.queueLoopEnabledKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import com.nanerbs25.vimusicrevamped.utils.suggestedMediaItemExtraKey
import com.nanerbs25.vimusicrevamped.utils.toast
import com.nanerbs25.vimusicrevamped.utils.windows
import com.valentinilk.shimmer.shimmer
import it.vfsfitvnm.compose.persist.PersistMapCleanup
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.compose.reordering.ReorderingLazyColumn
import it.vfsfitvnm.compose.reordering.animateItemPlacement
import it.vfsfitvnm.compose.reordering.draggedItem
import it.vfsfitvnm.compose.reordering.rememberReorderingState
import it.vfsfitvnm.compose.reordering.reorder
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.nextPage
import it.vfsfitvnm.innertube.requests.queue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@SuppressLint("UnusedContentLambdaTargetStateParameter")
@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun Queue(
    backgroundColorProvider: () -> Color,
    layoutState: BottomSheetState,
    modifier: Modifier = Modifier,
    onShowLyrics: () -> Unit = {},
    isShowingLyrics: Boolean = false,
    onShare: () -> Unit = {},
    onShowSleepTimer: () -> Unit = {},
    commentsEnabled: Boolean = false,
    isShowingComments: Boolean = false,
    onShowComments: () -> Unit = {},
) {
    val (colorPalette, typography) = LocalAppearance.current
    val thumbnailShape = LocalAppearance.current.thumbnailShape
    val windowInsets = WindowInsets.systemBars
    val horizontalBottomPaddingValues = windowInsets
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom).asPaddingValues()
    val context = LocalContext.current
    val density = LocalDensity.current
    val binder = LocalPlayerServiceBinder.current
    val mediaItem = binder?.player?.currentMediaItem

    var suggestions by persist<List<MediaItem>?>(tag = "queue/suggestions")
    var showSuggestions by remember { mutableStateOf(false) }

    PersistMapCleanup(tagPrefix = "queue/suggestions")

    val currentSongId = mediaItem?.mediaId
    var cachedBytes by remember(currentSongId) { mutableLongStateOf(0L) }
    var totalContentLength by remember(currentSongId) { mutableLongStateOf(0L) }

    LaunchedEffect(currentSongId, binder) {
        if (currentSongId != null && binder != null) {
            val songId = currentSongId
            while (isActive) {
                val videoCacheKey = "$songId:video"

                val (resolvedCached, resolvedTotal) = withContext(Dispatchers.IO) {
                    fun cachedForKey(key: String): Long {
                        val spanBytes = runCatching {
                            binder.cache.getCachedSpans(key).sumOf { span: CacheSpan -> span.length }
                        }.getOrDefault(0L)
                        val queriedBytes = runCatching {
                            binder.cache.getCachedBytes(key, 0L, Long.MAX_VALUE)
                        }.getOrDefault(0L)
                        val liveBytes = binder.getLiveCacheProgress(key)?.first ?: 0L
                        return maxOf(spanBytes, queriedBytes, liveBytes)
                    }

                    fun totalForKey(key: String): Long {
                        val liveTotal = binder.getLiveCacheProgress(key)?.second ?: 0L
                        val metadataLength = runCatching {
                            ContentMetadata.getContentLength(binder.cache.getContentMetadata(key))
                                .takeIf { it != C.LENGTH_UNSET.toLong() && it > 0L } ?: 0L
                        }.getOrDefault(0L)
                        return maxOf(liveTotal, metadataLength)
                    }

                    val cached = maxOf(cachedForKey(songId), cachedForKey(videoCacheKey))
                    val total = maxOf(totalForKey(songId), totalForKey(videoCacheKey))
                    cached to total
                }

                cachedBytes = resolvedCached
                totalContentLength = if (resolvedTotal > 0L) maxOf(resolvedTotal, resolvedCached) else 10_000_000L
                delay(200L)
            }
        }
    }

    val cacheProgress = if (totalContentLength > 0L) (cachedBytes.toFloat() / totalContentLength.toFloat()).coerceIn(0f, 1f) else 0f
    val isFullyCached = cacheProgress >= 0.95f || (currentSongId?.let { context.filesDir.resolve("downloads/$it.cache").exists() } == true)

    var isConfirmingRefetch by remember { mutableStateOf(false) }

    if (isConfirmingRefetch) {
        DefaultDialog(
            onDismiss = { isConfirmingRefetch = false }
        ) {
            BasicText(
                text = "Refetch Song Cache",
                style = typography.s.bold.color(colorPalette.text),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )
            BasicText(
                text = "Do you wanna refetch song data to cache?",
                style = typography.xs.copy(color = colorPalette.textSecondary),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                DialogTextButton(
                    text = "Cancel",
                    onClick = { isConfirmingRefetch = false }
                )
                Spacer(modifier = Modifier.width(8.dp))
                DialogTextButton(
                    text = "Refetch",
                    primary = true,
                    onClick = {
                        isConfirmingRefetch = false
                        mediaItem?.mediaId?.let { id ->
                            binder?.let { b ->
                                val p = b.player
                                val pos = p.currentPosition
                                runCatching { b.cache.removeResource(id) }
                                runCatching { b.cache.removeResource("$id:video") }
                                runCatching {
                                    b.cache.keys.filter { it.startsWith(id) }.forEach { key ->
                                        b.cache.removeResource(key)
                                    }
                                }
                                runCatching {
                                    context.filesDir.resolve("downloads/$id.cache").delete()
                                }
                                query {
                                    Database.deleteFormat(id)
                                }
                                p.setMediaItem(mediaItem, pos)
                                p.prepare()
                                p.play()
                                context.toast("Refetching song data at full speed...")
                            }
                        }
                    }
                )
            }
        }
    }

    BottomSheet(
        state = layoutState,
        modifier = modifier,
        collapsedContent = {
            val playerTint = colorPalette.background1
            val pillSurface = if (colorPalette.isDark) {
                lerp(playerTint, Color.White, 0.12f).copy(alpha = 0.85f)
            } else {
                colorPalette.background1
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.35f to playerTint.copy(alpha = 0.45f),
                            1.0f to playerTint.copy(alpha = 0.95f)
                        )
                    )
                    .padding(horizontal = 12.dp)
                    .padding(horizontalBottomPaddingValues)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        val lyricsBg = if (isShowingLyrics) colorPalette.accent else pillSurface
                        val lyricsTint = if (isShowingLyrics) colorPalette.onAccent else colorPalette.text

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 4.dp, bottomEnd = 4.dp))
                                .background(lyricsBg)
                                .animatedClickable(onClick = onShowLyrics)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.text),
                                contentDescription = "Lyrics",
                                colorFilter = ColorFilter.tint(lyricsTint),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1.25f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(pillSurface)
                                .animatedClickable { isConfirmingRefetch = true }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(if (isFullyCached) 1f else cacheProgress)
                                    .background(if (isFullyCached) colorPalette.accent.copy(alpha = 0.25f) else colorPalette.textDisabled.copy(alpha = 0.2f))
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.download),
                                    contentDescription = "Cache Progress",
                                    colorFilter = ColorFilter.tint(if (isFullyCached) colorPalette.accent else colorPalette.text),
                                    modifier = Modifier.size(16.dp)
                                )
                                BasicText(
                                    text = if (isFullyCached) "100%" else "${(cacheProgress * 100).toInt()}%",
                                    style = typography.xxs.semiBold.color(if (isFullyCached) colorPalette.accent else colorPalette.text)
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(pillSurface)
                                .animatedClickable(onClick = onShowSleepTimer)
                        ) {
                            val sleepTimerMillisLeft = binder?.sleepTimerMillisLeft?.collectAsState()?.value
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.alarm),
                                    contentDescription = "Sleep timer",
                                    colorFilter = ColorFilter.tint(colorPalette.text),
                                    modifier = Modifier.size(16.dp)
                                )
                                if (sleepTimerMillisLeft != null) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    BasicText(
                                        text = formatAsDuration(sleepTimerMillisLeft),
                                        style = typography.xxs.semiBold.color(colorPalette.accent),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        val clipboardManager = LocalClipboardManager.current
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(pillSurface)
                                .animatedCombinedClickable(
                                    onClick = onShare,
                                    onLongClick = {
                                        val url = mediaItem?.mediaId?.let { "https://music.youtube.com/watch?v=$it" } ?: ""
                                        if (url.isNotBlank()) {
                                            clipboardManager.setText(AnnotatedString(url))
                                            context.toast("Link copied to clipboard")
                                        } else {
                                            onShare()
                                        }
                                    }
                                )
                        ) {
                            Image(
                                painter = painterResource(R.drawable.share_social),
                                contentDescription = "Share",
                                colorFilter = ColorFilter.tint(colorPalette.text),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        val commentsBg = when {
                            !commentsEnabled -> pillSurface.copy(alpha = 0.45f)
                            isShowingComments -> colorPalette.accent
                            else -> pillSurface
                        }
                        val commentsTint = when {
                            !commentsEnabled -> colorPalette.textDisabled
                            isShowingComments -> colorPalette.onAccent
                            else -> colorPalette.text
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 20.dp, bottomEnd = 20.dp))
                                .background(commentsBg)
                                .alpha(if (commentsEnabled) 1f else 0.5f)
                                .animatedClickable(
                                    enabled = commentsEnabled,
                                    onClick = onShowComments
                                )
                        ) {
                            Image(
                                painter = painterResource(R.drawable.chat_bubble),
                                contentDescription = if (commentsEnabled) "Comments" else "Comments disabled",
                                colorFilter = ColorFilter.tint(commentsTint),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colorPalette.accent)
                            .animatedClickable { layoutState.expandSoft() }
                            .padding(horizontal = 18.dp)
                    ) {
                        BasicText(
                            text = "Queue",
                            style = typography.xs.semiBold.color(colorPalette.onAccent)
                        )
                    }
                }
            }
        }
    ) {
        val activeBinder = LocalPlayerServiceBinder.current
        activeBinder?.player ?: return@BottomSheet
        val player = activeBinder.player
        val isLoadingRadio by activeBinder.isLoadingRadio.collectAsState()

        var queueLoopEnabled by rememberPreference(queueLoopEnabledKey, defaultValue = false)
        val menuState = LocalMenuState.current
        val thumbnailSizeDp = Dimensions.thumbnails.song
        val thumbnailSizePx = thumbnailSizeDp.px

        var mediaItemIndex by remember {
            mutableIntStateOf(if (player.mediaItemCount == 0) -1 else player.currentMediaItemIndex)
        }
        var windows by remember { mutableStateOf(player.currentTimeline.windows) }
        var shouldBePlaying by remember { mutableStateOf(player.shouldBePlaying) }
        var isSavingToPlaylist by remember { mutableStateOf(false) }

        player.DisposableListener {
            object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    mediaItemIndex = if (player.mediaItemCount == 0) -1 else player.currentMediaItemIndex
                }

                override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                    windows = timeline.windows
                    mediaItemIndex = if (player.mediaItemCount == 0) -1 else player.currentMediaItemIndex
                }

                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    shouldBePlaying = player.shouldBePlaying
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    shouldBePlaying = player.shouldBePlaying
                }

                override fun onRepeatModeChanged(repeatMode: Int) {
                    queueLoopEnabled = repeatMode == Player.REPEAT_MODE_ALL
                }
            }
        }

        val currentWindowMediaItem = remember(windows, mediaItemIndex) {
            windows.getOrNull(mediaItemIndex)?.mediaItem ?: player.currentMediaItem
        }

        val firstWindowMediaItem = remember(windows.firstOrNull()?.mediaItem?.mediaId) {
            windows.firstOrNull()?.mediaItem ?: currentWindowMediaItem
        }

        val (queueSourceSubtitle, queueSourceTitle) = remember(firstWindowMediaItem?.mediaId) {
            val currentExtras = currentWindowMediaItem?.mediaMetadata?.extras
            val firstExtras = firstWindowMediaItem?.mediaMetadata?.extras
            val rawType = (currentExtras ?: firstExtras)?.getString(playingFromTypeExtraKey)?.trim()?.takeIf { it.isNotEmpty() }
            val rawName = (currentExtras ?: firstExtras)?.getString(playingFromNameExtraKey)?.trim()?.takeIf { it.isNotEmpty() }

            val firstSongTitle = firstWindowMediaItem?.mediaMetadata?.title?.toString()?.trim()
            val currentSongTitle = currentWindowMediaItem?.mediaMetadata?.title?.toString()?.trim()
            val seedSongTitle = firstSongTitle ?: currentSongTitle

            val isRandomOrMix = rawName == null ||
                    rawType.equals("song", ignoreCase = true) ||
                    rawType.equals("radio", ignoreCase = true) ||
                    rawType.equals("mix", ignoreCase = true) ||
                    (currentExtras?.getBoolean(suggestedMediaItemExtraKey) == true && rawName.isBlank())

            if (isRandomOrMix) {
                val title = if (!seedSongTitle.isNullOrBlank()) "$seedSongTitle - Mix" else "Mix"
                "PLAYING FROM" to title
            } else {
                val formattedType = when (rawType?.lowercase()) {
                    "daily_radio" -> "DAILY RADIO"
                    "daily_mix" -> "DAILY MIX"
                    else -> rawType?.uppercase() ?: "PLAYLIST"
                }
                "PLAYING FROM $formattedType" to rawName
            }
        }

        var previousMediaId by remember { mutableStateOf(windows.getOrNull(mediaItemIndex)?.mediaItem?.mediaId) }

        val shouldLoadSuggestions by remember {
            derivedStateOf {
                suggestions == null || suggestions?.isEmpty() == true
            }
        }

        val visibleSuggestions by remember(suggestions, windows) {
            derivedStateOf {
                suggestions
                    .orEmpty()
                    .filter { songItem ->
                        windows.none { window -> window.mediaItem.mediaId == songItem.mediaId }
                    }
            }
        }

        LaunchedEffect(mediaItemIndex, shouldLoadSuggestions) {
            runCatching {
                if (mediaItemIndex < 0 || mediaItemIndex >= windows.size) return@LaunchedEffect
                val newMediaId = windows[mediaItemIndex].mediaItem.mediaId
                if (previousMediaId == newMediaId && suggestions?.isNotEmpty() == true) return@LaunchedEffect
                previousMediaId = newMediaId

                withContext(Dispatchers.IO) {
                    suggestions = runCatching {
                        Innertube.nextPage(videoId = newMediaId)
                            ?.getOrNull()
                            ?.itemsPage
                            ?.items
                            ?.map { it.asMediaItem }
                    }.getOrNull() ?: emptyList()
                }
            }
        }

        if (isSavingToPlaylist) {
            var playlistName by remember(queueSourceTitle) {
                mutableStateOf(queueSourceTitle)
            }

            DefaultDialog(
                onDismiss = { isSavingToPlaylist = false }
            ) {
                BasicText(
                    text = "Save Queue to Playlist",
                    style = typography.s.bold.color(colorPalette.text),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
                BasicText(
                    text = "Create a new playlist with all ${windows.size} songs in your current queue.",
                    style = typography.xs.secondary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                )

                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Playlist name",
                            style = typography.xs.secondary
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colorPalette.text,
                        unfocusedTextColor = colorPalette.text,
                        focusedBorderColor = colorPalette.accent,
                        unfocusedBorderColor = colorPalette.textDisabled,
                        cursorColor = colorPalette.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    DialogTextButton(
                        text = "Cancel",
                        onClick = { isSavingToPlaylist = false }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    DialogTextButton(
                        text = "Save",
                        primary = true,
                        onClick = {
                            val trimmedName = playlistName.trim()
                            if (trimmedName.isEmpty()) {
                                context.toast("Enter a playlist name")
                                return@DialogTextButton
                            }
                            val itemsToSave = windows.map { it.mediaItem }
                            if (itemsToSave.isEmpty()) {
                                isSavingToPlaylist = false
                                return@DialogTextButton
                            }
                            transaction {
                                val playlistId = Database.insert(Playlist(name = trimmedName))
                                if (playlistId != -1L) {
                                    itemsToSave.forEachIndexed { index, item ->
                                        Database.insert(item)
                                        Database.insert(
                                            SongPlaylistMap(
                                                songId = item.mediaId,
                                                playlistId = playlistId,
                                                position = index
                                            )
                                        )
                                    }
                                }
                            }
                            isSavingToPlaylist = false
                            context.toast("Saved ${itemsToSave.size} songs to \"$trimmedName\"")
                        }
                    )
                }
            }
        }

        val lazyListState = rememberLazyListState()
        val suggestionsListState = rememberLazyListState()

        LaunchedEffect(layoutState.isExpanded, mediaItemIndex) {
            if (layoutState.isExpanded && mediaItemIndex >= 0) {
                runCatching {
                    lazyListState.animateScrollToItem(mediaItemIndex.coerceAtLeast(0))
                }
            }
        }

        val reorderingState = rememberReorderingState(
            lazyListState = lazyListState,
            key = windows,
            onDragEnd = { fromIndex, toIndex ->
                player.moveMediaItem(fromIndex, toIndex)
            }
        )

        LaunchedEffect(reorderingState.isDragging) {
            if (reorderingState.isDragging) {
                layoutState.expandSoft()
            }
        }

        val sheetNestedScrollConnection = remember(layoutState, showSuggestions) {
            val delegate = layoutState.preUpPostDownNestedScrollConnection
            val collapseThresholdPx = with(density) { 120.dp.toPx() }
            var pulledSheetDownPx = 0f
            var allowSheetPullThisGesture = false
            var gestureEvaluated = false

            fun settleSheetIfNeeded(velocityY: Float) {
                if (pulledSheetDownPx > 0f) {
                    val shouldCollapse = pulledSheetDownPx > collapseThresholdPx || velocityY > 650f
                    pulledSheetDownPx = 0f
                    allowSheetPullThisGesture = false
                    gestureEvaluated = false
                    if (shouldCollapse) {
                        layoutState.collapseSoft()
                    } else {
                        layoutState.expandSoft()
                    }
                } else {
                    allowSheetPullThisGesture = false
                    gestureEvaluated = false
                }
            }

            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val activeListState = if (showSuggestions) suggestionsListState else lazyListState

                    if (source == NestedScrollSource.UserInput && !gestureEvaluated && available.y != 0f) {
                        gestureEvaluated = true
                        allowSheetPullThisGesture = available.y > 0f && !activeListState.canScrollBackward
                    }

                    if (pulledSheetDownPx > 0f && available.y < 0f) {
                        val consumedByDelegate = delegate.onPreScroll(available, source)
                        pulledSheetDownPx = (pulledSheetDownPx + available.y).coerceAtLeast(0f)
                        return consumedByDelegate
                    }

                    return delegate.onPreScroll(available, source)
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    if (available.y > 0f) {
                        if (source != NestedScrollSource.UserInput || !allowSheetPullThisGesture) {
                            return Offset.Zero
                        }
                        val delegateConsumed = delegate.onPostScroll(consumed, available, source)
                        pulledSheetDownPx += available.y
                        return delegateConsumed
                    }
                    return delegate.onPostScroll(consumed, available, source)
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    return delegate.onPreFling(available)
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    val delegateResult = delegate.onPostFling(consumed, available)
                    settleSheetIfNeeded(available.y)
                    return delegateResult
                }
            }
        }

        val musicBarsTransition = updateTransition(
            targetState = if (reorderingState.isDragging) -1 else mediaItemIndex,
            label = "queuePlayingBars"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colorPalette.background1)
                .padding(
                    windowInsets
                        .only(WindowInsetsSides.Top)
                        .asPaddingValues()
                )
        ) {
            // Fixed Header Card: Drag Pill + Playing-From Source + Save Playlist & Loop Controls
            Surface(
                color = colorPalette.background2.copy(alpha = 0.72f),
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Drag handle indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 10.dp)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colorPalette.textDisabled.copy(alpha = 0.45f))
                    )

                    // Top row: Playing-From Source + Collapse Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            BasicText(
                                text = queueSourceSubtitle,
                                style = typography.xxs.semiBold.color(colorPalette.accent).copy(
                                    letterSpacing = 0.8.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            BasicText(
                                text = queueSourceTitle,
                                style = typography.m.bold.color(colorPalette.text),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colorPalette.background1)
                                .animatedClickable(onClick = layoutState::collapseSoft)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.chevron_down),
                                contentDescription = "Collapse queue",
                                colorFilter = ColorFilter.tint(colorPalette.text),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bottom row: Track Count + Save Playlist Button + Loop Toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BasicText(
                            text = if (windows.size == 1) "1 song" else "${windows.size} songs",
                            style = typography.xs.medium.secondary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )

                        // Save Queue into a Playlist Button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(colorPalette.accent.copy(alpha = 0.16f))
                                .border(
                                    BorderStroke(1.dp, colorPalette.accent.copy(alpha = 0.45f)),
                                    CircleShape
                                )
                                .animatedClickable {
                                    if (windows.isNotEmpty()) {
                                        isSavingToPlaylist = true
                                    } else {
                                        context.toast("Queue is empty")
                                    }
                                }
                                .padding(horizontal = 12.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.add),
                                contentDescription = "Save to playlist",
                                colorFilter = ColorFilter.tint(colorPalette.accent),
                                modifier = Modifier.size(14.dp)
                            )
                            BasicText(
                                text = "Save playlist",
                                style = typography.xxs.semiBold.color(colorPalette.accent)
                            )
                        }

                        // Loop Queue Toggle Pill
                        FilterChip(
                            selected = queueLoopEnabled,
                            onClick = {
                                val next = !queueLoopEnabled
                                queueLoopEnabled = next
                                player.repeatMode = if (next) {
                                    Player.REPEAT_MODE_ALL
                                } else {
                                    Player.REPEAT_MODE_OFF
                                }
                            },
                            shape = CircleShape,
                            label = {
                                Text(
                                    text = if (queueLoopEnabled) "Loop on" else "Loop off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (queueLoopEnabled) colorPalette.onAccent else colorPalette.text
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorPalette.accent,
                                selectedLabelColor = colorPalette.onAccent,
                                containerColor = colorPalette.background1,
                                labelColor = colorPalette.text
                            ),
                            modifier = Modifier.height(32.dp)
                        )
                    }
                }
            }

            // Song Lists + Bottom-Anchored Queue / Suggested Switcher with Fading Gradient
            Box(
                modifier = Modifier
                    .background(colorPalette.background1)
                    .weight(1f)
            ) {
                AnimatedContent(
                    targetState = showSuggestions,
                    transitionSpec = {
                        val slideDirection = if (targetState) {
                            AnimatedContentTransitionScope.SlideDirection.Left
                        } else {
                            AnimatedContentTransitionScope.SlideDirection.Right
                        }
                        slideIntoContainer(slideDirection) + fadeIn() togetherWith
                                slideOutOfContainer(slideDirection) + fadeOut()
                    },
                    modifier = Modifier.fillMaxSize()
                ) { suggesting ->
                    if (suggesting) {
                        LazyColumn(
                            state = suggestionsListState,
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 4.dp,
                                bottom = horizontalBottomPaddingValues.calculateBottomPadding() + 80.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .nestedScroll(sheetNestedScrollConnection)
                                .fillMaxSize()
                        ) {
                            itemsIndexed(visibleSuggestions) { _, songItem ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colorPalette.background2.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SongItem(
                                        song = songItem,
                                        thumbnailSizeDp = thumbnailSizeDp,
                                        thumbnailSizePx = thumbnailSizePx,
                                        modifier = Modifier.animatedClickable {
                                            menuState.display {
                                                BaseMediaItemMenu(
                                                    onDismiss = { menuState.hide() },
                                                    mediaItem = songItem,
                                                    onEnqueue = { activeBinder.player.enqueue(songItem) },
                                                    onPlayNext = { activeBinder.player.addNext(songItem) }
                                                )
                                            }
                                        },
                                        trailingContent = {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(end = 6.dp)
                                            ) {
                                                FilledTonalButton(
                                                    onClick = { activeBinder.player.addNext(songItem) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    colors = ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = colorPalette.background1,
                                                        contentColor = colorPalette.text
                                                    ),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    Text(
                                                        text = "Next",
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }

                                                Button(
                                                    onClick = { activeBinder.player.enqueue(songItem) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = colorPalette.accent,
                                                        contentColor = colorPalette.onAccent
                                                    ),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    Text(
                                                        text = "Queue",
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            if (isLoadingRadio || suggestions == null) {
                                item {
                                    Column(modifier = Modifier.shimmer()) {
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
                        ReorderingLazyColumn(
                            reorderingState = reorderingState,
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 4.dp,
                                bottom = horizontalBottomPaddingValues.calculateBottomPadding() + 80.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .nestedScroll(sheetNestedScrollConnection)
                                .fillMaxSize()
                        ) {
                            itemsIndexed(
                                items = windows,
                                key = { index, window -> "${window.uid.hashCode()}_$index" }
                            ) { i, window ->
                                val isPlayingThisMediaItem = mediaItemIndex == window.firstPeriodIndex
                                val cardShape = RoundedCornerShape(16.dp)
                                val cardBackground = if (isPlayingThisMediaItem) {
                                    colorPalette.accent.copy(alpha = 0.14f)
                                } else {
                                    colorPalette.background2.copy(alpha = 0.55f)
                                }

                                Box(
                                    modifier = Modifier
                                        .animateItemPlacement(this, reorderingState)
                                        .draggedItem(
                                            reorderingState = reorderingState,
                                            index = i
                                        )
                                        .fillMaxWidth()
                                        .clip(cardShape)
                                        .background(cardBackground)
                                        .animatedCombinedClickable(
                                            onLongClick = {
                                                menuState.display {
                                                    QueuedMediaItemMenu(
                                                        mediaItem = window.mediaItem,
                                                        indexInQueue = if (isPlayingThisMediaItem) null else window.firstPeriodIndex,
                                                        onDismiss = menuState::hide
                                                    )
                                                }
                                            },
                                            onClick = {
                                                if (isPlayingThisMediaItem) {
                                                    if (shouldBePlaying) {
                                                        activeBinder.player.pause()
                                                    } else {
                                                        activeBinder.player.play()
                                                    }
                                                } else {
                                                    activeBinder.player.seekToDefaultPosition(window.firstPeriodIndex)
                                                    activeBinder.player.playWhenReady = true
                                                }
                                            }
                                        )
                                ) {
                                    SongItem(
                                        song = window.mediaItem,
                                        thumbnailSizeDp = thumbnailSizeDp,
                                        thumbnailSizePx = thumbnailSizePx,
                                        onThumbnailContent = {
                                            musicBarsTransition.AnimatedVisibility(
                                                visible = { it == window.firstPeriodIndex },
                                                enter = fadeIn(tween(400)),
                                                exit = fadeOut(tween(400))
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .background(
                                                            color = Color.Black.copy(alpha = 0.45f),
                                                            shape = thumbnailShape
                                                        )
                                                        .size(Dimensions.thumbnails.song)
                                                ) {
                                                    if (shouldBePlaying) {
                                                        MusicBars(
                                                            color = colorPalette.onOverlay,
                                                            modifier = Modifier.height(24.dp)
                                                        )
                                                    } else {
                                                        Image(
                                                            painter = painterResource(R.drawable.play),
                                                            contentDescription = null,
                                                            colorFilter = ColorFilter.tint(colorPalette.onOverlay),
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        trailingContent = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(end = 6.dp)
                                            ) {
                                                BasicText(
                                                    text = "${i + 1}",
                                                    style = typography.xxs.semiBold.color(
                                                        if (isPlayingThisMediaItem) {
                                                            colorPalette.accent
                                                        } else {
                                                            colorPalette.textDisabled
                                                        }
                                                    )
                                                )

                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(colorPalette.background1.copy(alpha = 0.65f))
                                                        .reorder(reorderingState = reorderingState, index = i)
                                                ) {
                                                    Image(
                                                        painter = painterResource(R.drawable.reorder),
                                                        contentDescription = "Reorder",
                                                        colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom-Anchored Segmented Pill Switcher with Fading Gradient Background
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(1f)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.35f to colorPalette.background1.copy(alpha = 0.88f),
                                1.0f to colorPalette.background1
                            )
                        )
                        .padding(horizontalBottomPaddingValues)
                        .padding(start = 12.dp, end = 12.dp, top = 22.dp, bottom = 10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorPalette.background2,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, colorPalette.textDisabled.copy(alpha = 0.18f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val options = listOf("Queue (${windows.size})", "Suggested")
                            options.forEachIndexed { index, label ->
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = options.size
                                    ),
                                    onClick = { showSuggestions = (index == 1) },
                                    selected = if (index == 0) !showSuggestions else showSuggestions,
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = colorPalette.accent,
                                        activeContentColor = colorPalette.onAccent,
                                        inactiveContainerColor = Color.Transparent,
                                        inactiveContentColor = colorPalette.text,
                                        activeBorderColor = Color.Transparent,
                                        inactiveBorderColor = Color.Transparent
                                    ),
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}