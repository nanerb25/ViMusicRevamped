package com.nanerbs25.vimusicrevamped.ui.screens.home

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.media3.common.MediaItem
import android.content.SharedPreferences
import coil.compose.AsyncImage
import com.valentinilk.shimmer.shimmer as shimmerEffect
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.requests.relatedPage
import it.vfsfitvnm.innertube.requests.searchPage
import it.vfsfitvnm.innertube.utils.from
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.Album
import com.nanerbs25.vimusicrevamped.models.PlaylistPreview
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.ShimmerHost
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.NonQueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextPlaceholder
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItem
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.items.ArtistItem
import com.nanerbs25.vimusicrevamped.ui.items.ArtistItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.items.PlaylistItem
import com.nanerbs25.vimusicrevamped.ui.items.PlaylistItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.items.SongItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.ui.styling.shimmer
import com.nanerbs25.vimusicrevamped.utils.SnapLayoutInfoProvider
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.asSuggested
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.forcePlay
import com.nanerbs25.vimusicrevamped.utils.isLandscape
import com.nanerbs25.vimusicrevamped.utils.playlistTasteNamePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTastePlayTimePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTasteSongPlayTimePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.preferences
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun QuickPicks(
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onSearchClick: () -> Unit,
) {
    val (colorPalette, typography) = LocalAppearance.current
    val context = LocalContext.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val density = LocalDensity.current

    var mostPlayed by persist<List<Song>?>("home/mostPlayed")
    var recentlyPlayed by persist<List<Song>?>("home/recentlyPlayed")
    var relatedPageResult by persist<Result<Innertube.RelatedPage?>?>(tag = "home/relatedPageResult")
    var seedSignature by persist<List<String>?>("home/relatedSeedSignature")
    var lastRefreshEpoch by persist<Int?>("home/lastRefreshEpoch")
    var speedDialSongs by persist<List<SpeedDialSong>?>("home/speedDialSongs")

    LaunchedEffect(mostPlayed, recentlyPlayed, relatedPageResult) {
        val playedEntries = (mostPlayed.orEmpty() + recentlyPlayed.orEmpty())
            .distinctBy(Song::id)
            .map(Song::asSpeedDialSong)
        val frequentEntries = playedEntries.take(6)
        val frequentIds = frequentEntries.mapTo(mutableSetOf()) { it.mediaItem.mediaId }
        val relatedEntries = relatedPageResult?.getOrNull()?.songs.orEmpty()
            .map(Innertube.SongItem::asSpeedDialSong)
            .filterNot { it.mediaItem.mediaId in frequentIds }

        speedDialSongs = (frequentEntries + relatedEntries + playedEntries.drop(6))
            .distinctBy { it.mediaItem.mediaId }
            .take(27)
    }

    var refreshTrigger by remember { mutableStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }
    var playlistTasteRevision by remember { mutableStateOf(0) }

    DisposableEffect(context) {
        val preferences = context.preferences
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key?.startsWith(playlistTastePlayTimePreferencePrefix) == true) {
                playlistTasteRevision++
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    // Use plain float state for drag position — read/write directly in scroll callbacks
    // without launching coroutines on every frame, then use Animatable only for spring-backs.
    var pullOffsetRaw by remember { mutableStateOf(0f) }
    val pullOffsetAnim = remember { Animatable(0f) }
    // The visible offset is the raw drag value (or animated spring-back)
    val pullOffsetPx = if (pullOffsetAnim.isRunning) pullOffsetAnim.value else pullOffsetRaw
    val refreshThresholdPx = with(density) { 72.dp.toPx() }
    val maxPullPx = with(density) { 120.dp.toPx() }

    val scrollState = rememberScrollState()
    val quickPicksLazyGridState = rememberLazyGridState()
    val speedDialLazyListState = rememberLazyListState()

    LaunchedEffect(refreshTrigger, playlistTasteRevision) {
        val forceRefresh = refreshTrigger > 0
        var handledManualRefresh = false
        try {
            val songTaste = combine(
                Database.mostPlayed(limit = 27).distinctUntilChanged(),
                Database.recentlyPlayed(limit = 15).distinctUntilChanged(),
                Database.favorites().distinctUntilChanged(),
                Database.songsByRowIdDesc().distinctUntilChanged(),
                Database.artistsByRowIdDesc().distinctUntilChanged()
            ) { played, recentPlayed, favorites, recentLibrary, bookmarkedArtists ->
                ListeningTasteProfile(
                    mostPlayed = played,
                    recentlyPlayed = recentPlayed,
                    favorites = favorites,
                    recentSongs = recentLibrary.take(30),
                    bookmarkedArtistNames = bookmarkedArtists
                        .mapNotNull { it.name?.trim()?.lowercase()?.takeIf(String::isNotEmpty) }
                        .toSet()
                )
            }

            combine(
                songTaste,
                Database.mostListenedAlbums().distinctUntilChanged(),
                Database.mostListenedPlaylists().distinctUntilChanged()
            ) { profile, albums, playlists ->
                profile.copy(mostListenedAlbums = albums, mostListenedPlaylists = playlists)
            }.collect { databaseProfile ->
                val playlistTastes = context.preferences.all.entries
                    .mapNotNull { (key, value) ->
                        if (!key.startsWith(playlistTastePlayTimePreferencePrefix)) return@mapNotNull null
                        val browseId = key.removePrefix(playlistTastePlayTimePreferencePrefix)
                        val playTimeMs = value as? Long ?: return@mapNotNull null
                        val name = context.preferences.getString(
                            playlistTasteNamePreferencePrefix + browseId,
                            null
                        ) ?: return@mapNotNull null
                        PlaylistTaste(browseId, name, playTimeMs)
                    }
                    .sortedByDescending(PlaylistTaste::playTimeMs)
                    .take(12)
                val playlistSongTastes = context.preferences.all.entries
                    .mapNotNull { (key, value) ->
                        if (!key.startsWith(playlistTasteSongPlayTimePreferencePrefix)) return@mapNotNull null
                        val videoId = key.removePrefix(playlistTasteSongPlayTimePreferencePrefix)
                        val playTimeMs = value as? Long ?: return@mapNotNull null
                        PlaylistSongTaste(videoId, playTimeMs)
                    }
                    .sortedByDescending(PlaylistSongTaste::playTimeMs)
                    .take(60)
                val profile = databaseProfile.copy(
                    directPlaylistTastes = playlistTastes,
                    directPlaylistSongTastes = playlistSongTastes
                )

                mostPlayed = profile.mostPlayed
                recentlyPlayed = profile.recentlyPlayed
                val dailyEpoch = (System.currentTimeMillis() / 86_400_000L).toInt()
                val seeds = selectTasteSeeds(profile, refreshTrigger + dailyEpoch)
                val profileSignature = buildList {
                    add("day:$dailyEpoch")
                    addAll(seeds.map { "seed:$it" })
                    addAll(profile.mostPlayed.take(9).map {
                        "played:${it.id}:${it.totalPlayTimeMs / 600_000L}"
                    })
                    addAll(profile.recentlyPlayed.take(9).map { "recent:${it.id}" })
                    addAll(profile.favorites.take(9).map { "favorite:${it.id}" })
                    addAll(profile.bookmarkedArtistNames.sorted().map { "artist:$it" })
                    addAll(profile.mostListenedAlbums.take(8).map { "album:${it.id}:${it.title}" })
                    addAll(profile.mostListenedPlaylists.take(8).map {
                        "playlist:${it.playlist.browseId}:${it.playlist.name}:${it.songCount}"
                    })
                    addAll(profile.directPlaylistTastes.map {
                        "onlinePlaylist:${it.browseId}:${it.name}:${it.playTimeMs / 60_000L}"
                    })
                    addAll(profile.directPlaylistSongTastes.take(12).map {
                        "onlinePlaylistSong:${it.videoId}:${it.playTimeMs / 60_000L}"
                    })
                }
                val shouldFetch = relatedPageResult == null ||
                    relatedPageResult?.isFailure == true ||
                    seedSignature != profileSignature ||
                    (forceRefresh && !handledManualRefresh && lastRefreshEpoch != refreshTrigger)

                if (shouldFetch) {
                    seedSignature = profileSignature
                    relatedPageResult = fetchPersonalizedRelatedPage(seeds, profile)
                    lastRefreshEpoch = refreshTrigger
                    if (forceRefresh && !handledManualRefresh) {
                        handledManualRefresh = true
                        isRefreshing = false
                        pullOffsetRaw = 0f
                        pullOffsetAnim.animateTo(0f, tween(220))
                    }
                } else if (forceRefresh && !handledManualRefresh) {
                    handledManualRefresh = true
                    isRefreshing = false
                    pullOffsetRaw = 0f
                    pullOffsetAnim.animateTo(0f, tween(220))
                }
            }
        } finally {
            if (isRefreshing) {
                isRefreshing = false
                pullOffsetRaw = 0f
                pullOffsetAnim.animateTo(0f, tween(220))
            }
        }
    }

    val pullToRefreshConnection = remember(scrollState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!isRefreshing && source == NestedScrollSource.Drag && available.y < 0f && pullOffsetRaw > 0f) {
                    val consumed = maxOf(available.y, -pullOffsetRaw)
                    pullOffsetRaw = (pullOffsetRaw + consumed).coerceAtLeast(0f)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!isRefreshing && source == NestedScrollSource.Drag && available.y > 0f && scrollState.value == 0) {
                    // Apply rubber-band resistance: progressively harder to pull
                    val resistance = 1f - (pullOffsetRaw / maxPullPx).coerceIn(0f, 0.85f)
                    val delta = available.y * 0.5f * resistance
                    pullOffsetRaw = (pullOffsetRaw + delta).coerceIn(0f, maxPullPx)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!isRefreshing && pullOffsetRaw > 0f) {
                    if (pullOffsetRaw >= refreshThresholdPx) {
                        isRefreshing = true
                        refreshTrigger++
                        // Snap to hold position
                        pullOffsetRaw = refreshThresholdPx
                        pullOffsetAnim.snapTo(refreshThresholdPx)
                    } else {
                        // Spring back to 0
                        pullOffsetAnim.snapTo(pullOffsetRaw)
                        pullOffsetRaw = 0f
                        pullOffsetAnim.animateTo(0f, tween(220))
                    }
                }
                return Velocity.Zero
            }
        }
    }

    val trending = mostPlayed?.firstOrNull() ?: recentlyPlayed?.firstOrNull()

    val songThumbnailSizeDp = Dimensions.thumbnails.song
    val songThumbnailSizePx = songThumbnailSizeDp.px
    val albumThumbnailSizeDp = 108.dp
    val albumThumbnailSizePx = albumThumbnailSizeDp.px
    val artistThumbnailSizeDp = 92.dp
    val artistThumbnailSizePx = artistThumbnailSizeDp.px
    val playlistThumbnailSizeDp = 108.dp
    val playlistThumbnailSizePx = playlistThumbnailSizeDp.px

    val endPaddingValues = windowInsets.only(WindowInsetsSides.End).asPaddingValues()

    val sectionTextModifier = Modifier
        .padding(horizontal = 16.dp)
        .padding(top = 24.dp, bottom = 8.dp)
        .padding(endPaddingValues)

    val topInset = windowInsets.only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(pullToRefreshConnection)
    ) {
        val quickPicksLazyGridItemWidthFactor = if (isLandscape && maxWidth * 0.475f >= 320.dp) {
            0.475f
        } else {
            0.9f
        }

        val snapLayoutInfoProvider = remember(quickPicksLazyGridState) {
            SnapLayoutInfoProvider(
                lazyGridState = quickPicksLazyGridState,
                positionInLayout = { layoutSize, itemSize ->
                    (layoutSize * quickPicksLazyGridItemWidthFactor / 2f - itemSize / 2f)
                }
            )
        }

        val speedDialSnapLayoutInfoProvider = remember(speedDialLazyListState) {
            SnapLayoutInfoProvider(speedDialLazyListState)
        }

        val itemInHorizontalGridWidth = maxWidth * quickPicksLazyGridItemWidthFactor

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    windowInsets
                        .only(WindowInsetsSides.Bottom)
                        .asPaddingValues()
                )
        ) {
            Spacer(modifier = Modifier.height(topInset + Dimensions.headerHeight))

            BasicText(
                text = "Speed Dial",
                style = typography.m.semiBold,
                modifier = sectionTextModifier
            )

            val isInitialLoading = relatedPageResult == null
            val speedDialSongsList = speedDialSongs.orEmpty()
            val speedDialPageCount = when {
                isInitialLoading -> 3
                speedDialSongsList.isNotEmpty() -> ((speedDialSongsList.size + 8) / 9).coerceIn(1, 3)
                else -> 1
            }
            val speedDialPageHeight = 112.dp * 3 + 12.dp * 2 + 16.dp

            LazyRow(
                state = speedDialLazyListState,
                flingBehavior = rememberSnapFlingBehavior(speedDialSnapLayoutInfoProvider),
                contentPadding = endPaddingValues,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(speedDialPageHeight)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        androidx.compose.ui.graphics.lerp(
                            colorPalette.background0,
                            colorPalette.background1,
                            0.55f
                        )
                    )
            ) {
                items(items = (0 until speedDialPageCount).toList(), key = { it }) { pageIndex ->
                    val pageSongs = speedDialSongs.orEmpty().drop(pageIndex * 9).take(9)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillParentMaxWidth()
                            .height(speedDialPageHeight)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        repeat(3) { rowIndex ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                repeat(3) { columnIndex ->
                                    val song = pageSongs.getOrNull(rowIndex * 3 + columnIndex)
                                    if (song == null) {
                                        if (isInitialLoading) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(112.dp)
                                                    .shimmerEffect()
                                                    .background(colorPalette.shimmer, RoundedCornerShape(12.dp))
                                            )
                                        } else {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(112.dp)
                                            )
                                        }
                                    } else {
                                        SpeedDialSongTile(
                                            song = song,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                val mediaItem = song.mediaItem.asSuggested()
                                                binder?.stopRadio()
                                                binder?.player?.forcePlay(mediaItem)
                                                binder?.setupRadio(
                                                    NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId)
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

            val currentSpeedDialPage = speedDialLazyListState.firstVisibleItemIndex
                .coerceIn(0, speedDialPageCount - 1)
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp)
            ) {
                repeat(speedDialPageCount) { page ->
                    Box(
                        modifier = Modifier
                            .size(
                                width = if (page == currentSpeedDialPage) 16.dp else 6.dp,
                                height = 6.dp
                            )
                            .clip(CircleShape)
                            .background(
                                if (page == currentSpeedDialPage) colorPalette.accent
                                else colorPalette.textDisabled.copy(alpha = 0.55f)
                            )
                    )
                }
            }

            BasicText(
                text = "Trending songs for you",
                style = typography.m.semiBold,
                modifier = sectionTextModifier
            )

            relatedPageResult?.getOrNull()?.let { related ->
                val quickPickSongs = remember(related.songs, trending?.id) {
                    related.songs.orEmpty()
                        .filterNot { it.key == trending?.id }
                        .take(if (trending == null) 20 else 19)
                }
                val dailyDiscoverSongs = remember(related.songs, quickPickSongs, trending?.id) {
                    val alreadyShown = quickPickSongs.mapTo(mutableSetOf(), Innertube.SongItem::key)
                    related.songs.orEmpty()
                        .filterNot { it.key == trending?.id || it.key in alreadyShown }
                        .take(12)
                }

                LazyHorizontalGrid(
                    state = quickPicksLazyGridState,
                    rows = GridCells.Fixed(4),
                    flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider),
                    contentPadding = endPaddingValues,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((songThumbnailSizeDp + Dimensions.itemsVerticalPadding * 2) * 4)
                ) {
                    trending?.let { song ->
                        item(key = "trending_${song.id}") {
                            SongItem(
                                song = song,
                                thumbnailSizePx = songThumbnailSizePx,
                                thumbnailSizeDp = songThumbnailSizeDp,
                                trailingContent = {
                                    Image(
                                        painter = painterResource(R.drawable.star),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(colorPalette.accent),
                                        modifier = Modifier
                                            .size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .combinedClickable(
                                        onLongClick = {
                                            menuState.display {
                                                NonQueuedMediaItemMenu(
                                                    onDismiss = menuState::hide,
                                                    mediaItem = song.asMediaItem,
                                                    onRemoveFromQuickPicks = {
                                                        query {
                                                            Database.clearEventsFor(song.id)
                                                        }
                                                    }
                                                )
                                            }
                                        },
                                        onClick = {
                                            val mediaItem = song.asMediaItem.asSuggested()
                                            binder?.stopRadio()
                                            binder?.player?.forcePlay(mediaItem)
                                            binder?.setupRadio(
                                                NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId)
                                            )
                                        }
                                    )
                                    .animateItemPlacement()
                                    .width(itemInHorizontalGridWidth)
                            )
                        }
                    }

                    items(
                        items = quickPickSongs,
                        key = Innertube.SongItem::key
                    ) { song ->
                        SongItem(
                            song = song,
                            thumbnailSizePx = songThumbnailSizePx,
                            thumbnailSizeDp = songThumbnailSizeDp,
                            modifier = Modifier
                                .combinedClickable(
                                    onLongClick = {
                                        menuState.display {
                                            NonQueuedMediaItemMenu(
                                                onDismiss = menuState::hide,
                                                mediaItem = song.asMediaItem
                                            )
                                        }
                                    },
                                    onClick = {
                                        val mediaItem = song.asMediaItem.asSuggested()
                                        binder?.stopRadio()
                                        binder?.player?.forcePlay(mediaItem)
                                        binder?.setupRadio(
                                            NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId)
                                        )
                                    }
                                )
                                .animateItemPlacement()
                                .width(itemInHorizontalGridWidth)
                        )
                    }
                }

                if (dailyDiscoverSongs.isNotEmpty()) {
                    BasicText(
                        text = "Your Daily Discover",
                        style = typography.m.semiBold,
                        modifier = sectionTextModifier
                    )

                    LazyRow(contentPadding = endPaddingValues) {
                        items(
                            items = dailyDiscoverSongs,
                            key = Innertube.SongItem::key
                        ) { song ->
                            SongItem(
                                song = song,
                                thumbnailSizePx = songThumbnailSizePx,
                                thumbnailSizeDp = songThumbnailSizeDp,
                                modifier = Modifier
                                    .combinedClickable(
                                        onLongClick = {
                                            menuState.display {
                                                NonQueuedMediaItemMenu(
                                                    onDismiss = menuState::hide,
                                                    mediaItem = song.asMediaItem
                                                )
                                            }
                                        },
                                        onClick = {
                                            val mediaItem = song.asMediaItem.asSuggested()
                                            binder?.stopRadio()
                                            binder?.player?.forcePlay(mediaItem)
                                            binder?.setupRadio(
                                                NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId)
                                            )
                                        }
                                    )
                                    .width(itemInHorizontalGridWidth)
                            )
                        }
                    }
                }

                related.albums?.let { albums ->
                    BasicText(
                        text = "Albums for you",
                        style = typography.m.semiBold,
                        modifier = sectionTextModifier
                    )

                    LazyRow(contentPadding = endPaddingValues) {
                        items(
                            items = albums,
                            key = Innertube.AlbumItem::key
                        ) { album ->
                            AlbumItem(
                                album = album,
                                thumbnailSizePx = albumThumbnailSizePx,
                                thumbnailSizeDp = albumThumbnailSizeDp,
                                alternative = true,
                                modifier = Modifier
                                    .clickable(onClick = { onAlbumClick(album.key) })
                            )
                        }
                    }
                }

                related.artists?.let { artists ->
                    BasicText(
                        text = "Similar artists",
                        style = typography.m.semiBold,
                        modifier = sectionTextModifier
                    )

                    LazyRow(contentPadding = endPaddingValues) {
                        items(
                            items = artists,
                            key = Innertube.ArtistItem::key,
                        ) { artist ->
                            ArtistItem(
                                artist = artist,
                                thumbnailSizePx = artistThumbnailSizePx,
                                thumbnailSizeDp = artistThumbnailSizeDp,
                                alternative = true,
                                modifier = Modifier
                                    .clickable(onClick = { onArtistClick(artist.key) })
                            )
                        }
                    }
                }

                related.playlists?.let { playlists ->
                    BasicText(
                        text = "Mixes and playlists for you",
                        style = typography.m.semiBold,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(top = 24.dp, bottom = 8.dp)
                    )

                    LazyRow(contentPadding = endPaddingValues) {
                        items(
                            items = playlists,
                            key = Innertube.PlaylistItem::key,
                        ) { playlist ->
                            PlaylistItem(
                                playlist = playlist,
                                thumbnailSizePx = playlistThumbnailSizePx,
                                thumbnailSizeDp = playlistThumbnailSizeDp,
                                alternative = true,
                                modifier = Modifier
                                    .clickable(onClick = { onPlaylistClick(playlist.key) })
                            )
                        }
                    }
                }

                Unit
            } ?: relatedPageResult?.exceptionOrNull()?.let {
                BasicText(
                    text = "An error has occurred",
                    style = typography.s.secondary.center,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(all = 16.dp)
                )
            } ?: ShimmerHost {
                repeat(4) {
                    SongItemPlaceholder(
                        thumbnailSizeDp = songThumbnailSizeDp,
                    )
                }

                TextPlaceholder(modifier = sectionTextModifier)

                Row {
                    repeat(2) {
                        AlbumItemPlaceholder(
                            thumbnailSizeDp = albumThumbnailSizeDp,
                            alternative = true
                        )
                    }
                }

                TextPlaceholder(modifier = sectionTextModifier)

                Row {
                    repeat(2) {
                        ArtistItemPlaceholder(
                            thumbnailSizeDp = albumThumbnailSizeDp,
                            alternative = true
                        )
                    }
                }

                TextPlaceholder(modifier = sectionTextModifier)

                Row {
                    repeat(2) {
                        PlaylistItemPlaceholder(
                            thumbnailSizeDp = albumThumbnailSizeDp,
                            alternative = true
                        )
                    }
                }
            }
        }

        Header(
            title = "Home",
            scrollState = scrollState,
            topInset = topInset,
            translateWithScroll = false,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (pullOffsetPx > 1f || isRefreshing) {
            val progress = (pullOffsetPx / refreshThresholdPx).coerceIn(0f, 1f)
            val indicatorSizePx = with(density) { 40.dp.toPx() }
            PullToRefreshIndicator(
                isRefreshing = isRefreshing,
                progress = progress,
                backgroundColor = colorPalette.background1,
                accentColor = colorPalette.accent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topInset + Dimensions.headerHeight - 16.dp)
                    .zIndex(2f)
                    .graphicsLayer {
                        translationY = (pullOffsetPx - indicatorSizePx * 0.5f).coerceAtLeast(0f)
                        alpha = if (isRefreshing) 1f else progress.coerceIn(0.15f, 1f)
                        val scale = if (isRefreshing) 1f else (0.75f + 0.25f * progress)
                        scaleX = scale
                        scaleY = scale
                    }
            )
        }

        FloatingActionsContainerWithScrollToTop(
            scrollState = scrollState,
            iconId = R.drawable.search,
            onClick = onSearchClick
        )
    }
}

@Composable
private fun PullToRefreshIndicator(
    isRefreshing: Boolean,
    progress: Float,
    backgroundColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition()
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .shadow(elevation = 6.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(backgroundColor)
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val strokeWidth = 2.5.dp.toPx()
            val startAngle = if (isRefreshing) spinAngle else (-90f + progress * 140f)
            val sweepAngle = if (isRefreshing) 270f else (progress * 280f).coerceAtLeast(20f)
            drawArc(
                color = accentColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

private data class SpeedDialSong(
    val mediaItem: MediaItem,
    val title: String,
    val artist: String?,
    val thumbnailUrl: String?
)

private fun Song.asSpeedDialSong() = SpeedDialSong(
    mediaItem = asMediaItem,
    title = title,
    artist = artistsText,
    thumbnailUrl = thumbnailUrl
)

private fun Innertube.SongItem.asSpeedDialSong() = SpeedDialSong(
    mediaItem = asMediaItem,
    title = info?.name.orEmpty(),
    artist = authors?.joinToString("") { it.name.orEmpty() },
    thumbnailUrl = thumbnail?.url
)

@Composable
private fun SpeedDialSongTile(
    song: SpeedDialSong,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val (_, typography) = LocalAppearance.current
    val tileShape = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .then(modifier)
            .fillMaxWidth()
            .height(112.dp)
            .clip(tileShape)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = song.thumbnailUrl?.thumbnail(112.dp.px),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(58.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                    )
                )
        )

        BasicText(
            text = song.title,
            style = typography.xxs.semiBold.copy(color = Color.White),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 7.dp)
        )
    }
}

private data class ListeningTasteProfile(
    val mostPlayed: List<Song>,
    val recentlyPlayed: List<Song>,
    val favorites: List<Song>,
    val recentSongs: List<Song>,
    val bookmarkedArtistNames: Set<String>,
    val mostListenedAlbums: List<Album> = emptyList(),
    val mostListenedPlaylists: List<PlaylistPreview> = emptyList(),
    val directPlaylistTastes: List<PlaylistTaste> = emptyList(),
    val directPlaylistSongTastes: List<PlaylistSongTaste> = emptyList()
)

private data class PlaylistTaste(
    val browseId: String,
    val name: String,
    val playTimeMs: Long
)

private data class PlaylistSongTaste(
    val videoId: String,
    val playTimeMs: Long
)

private val artistSplitRegex = Regex("""\s*(?:,|&|feat\.?|ft\.?|×| x )\s*""", RegexOption.IGNORE_CASE)

private fun extractArtistTokens(raw: String?): List<String> {
    val normalized = raw?.trim()?.lowercase().orEmpty()
    if (normalized.isEmpty()) return emptyList()
    return buildList {
        add(normalized)
        artistSplitRegex.split(normalized)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .forEach(::add)
    }.distinct()
}

private fun selectTasteSeeds(profile: ListeningTasteProfile, refreshEpoch: Int = 0): List<String> {
    val recentPool = (profile.recentlyPlayed + profile.recentSongs).distinctBy(Song::id)
    val corePool = (profile.mostPlayed + profile.favorites.take(10)).distinctBy(Song::id)

    val combinedPool = buildList {
        val maxLen = maxOf(recentPool.size, corePool.size)
        for (i in 0 until maxLen) {
            recentPool.getOrNull(i)?.let(::add)
            corePool.getOrNull(i)?.let(::add)
        }
    }.distinctBy(Song::id)

    if (combinedPool.isEmpty() && profile.directPlaylistSongTastes.isEmpty()) return emptyList()

    val rotatedPool = if (refreshEpoch > 0 && combinedPool.size > 3) {
        val shift = (refreshEpoch * 2) % combinedPool.size
        combinedPool.drop(shift) + combinedPool.take(shift)
    } else {
        combinedPool
    }

    val chosenIds = profile.directPlaylistSongTastes
        .take(1)
        .mapTo(mutableListOf(), PlaylistSongTaste::videoId)
    val seenArtists = mutableSetOf<String>()

    for (song in rotatedPool) {
        if (chosenIds.size >= 3) break
        val primaryArtist = extractArtistTokens(song.artistsText).firstOrNull()
        if (primaryArtist == null || seenArtists.add(primaryArtist)) {
            chosenIds.add(song.id)
        }
    }

    for (song in rotatedPool) {
        if (chosenIds.size >= 3) break
        if (song.id !in chosenIds) {
            chosenIds.add(song.id)
        }
    }

    return chosenIds
}

private suspend fun fetchPersonalizedRelatedPage(
    seeds: List<String>,
    profile: ListeningTasteProfile
): Result<Innertube.RelatedPage?> = withContext(Dispatchers.IO) {
    val results = coroutineScope {
        seeds.map { seedId ->
            async { Innertube.relatedPage(videoId = seedId) }
        }.awaitAll()
    }

    val relatedPages = results.mapNotNull { it?.getOrNull() }
    val needsSongs = relatedPages.none { !it.songs.isNullOrEmpty() }
    val needsAlbums = relatedPages.none { !it.albums.isNullOrEmpty() }
    val needsPlaylists = relatedPages.none { !it.playlists.isNullOrEmpty() }
    val songSearchQueries = buildList {
        (profile.mostPlayed + profile.recentlyPlayed + profile.favorites)
            .distinctBy(Song::id)
            .take(3)
            .forEach { song ->
                add("${song.title} ${song.artistsText.orEmpty()}".trim())
            }
    }
        .filter(String::isNotBlank)
        .distinct()
        .take(3)
        .ifEmpty { listOf("trending music", "popular music") }
    val albumSearchQueries = buildList {
        profile.mostListenedAlbums.take(3).forEach { album ->
            add("${album.title.orEmpty()} ${album.authorsText.orEmpty()}".trim())
        }
        addAll(songSearchQueries)
    }.filter(String::isNotBlank).distinct().take(3).ifEmpty { listOf("popular albums") }
    val playlistSearchQueries = buildList {
        profile.directPlaylistTastes.take(5).forEach { add(it.name) }
        profile.mostListenedPlaylists.take(5).forEach { add(it.playlist.name) }
        profile.directPlaylistSongTastes.take(2).forEach { taste ->
            addAll((profile.mostPlayed + profile.recentlyPlayed).firstOrNull { it.id == taste.videoId }
                ?.let { listOf("${it.title} ${it.artistsText.orEmpty()}".trim()) }
                .orEmpty())
        }
        addAll(songSearchQueries)
    }.filter(String::isNotBlank).distinct().take(3).ifEmpty { listOf("popular music mixes") }

    val (searchedSongs, searchedAlbums, searchedPlaylists) = coroutineScope {
        val songs = async {
            if (!needsSongs) emptyList() else {
                val found = mutableListOf<Innertube.SongItem>()
                for (query in songSearchQueries) {
                    found += Innertube.searchPage(
                        query = query,
                        params = Innertube.SearchFilter.Song.value,
                        fromMusicShelfRendererContent = Innertube.SongItem::from
                    )?.getOrNull()?.items.orEmpty()
                }
                found
            }
        }
        val albums = async {
            if (!needsAlbums) emptyList() else {
                val found = mutableListOf<Innertube.AlbumItem>()
                for (query in albumSearchQueries) {
                    found += Innertube.searchPage(
                        query = query,
                        params = Innertube.SearchFilter.Album.value,
                        fromMusicShelfRendererContent = Innertube.AlbumItem::from
                    )?.getOrNull()?.items.orEmpty()
                }
                found
            }
        }
        val playlists = async {
            if (!needsPlaylists) emptyList() else {
                val found = mutableListOf<Innertube.PlaylistItem>()
                for (query in playlistSearchQueries) {
                    found += Innertube.searchPage(
                        query = query,
                        params = Innertube.SearchFilter.FeaturedPlaylist.value,
                        fromMusicShelfRendererContent = Innertube.PlaylistItem::from
                    )?.getOrNull()?.items.orEmpty()
                    found += Innertube.searchPage(
                        query = query,
                        params = Innertube.SearchFilter.CommunityPlaylist.value,
                        fromMusicShelfRendererContent = Innertube.PlaylistItem::from
                    )?.getOrNull()?.items.orEmpty()
                }
                found.distinctBy(Innertube.PlaylistItem::key)
            }
        }
        Triple(songs.await(), albums.await(), playlists.await())
    }

    val pages = relatedPages + Innertube.RelatedPage(
        songs = searchedSongs.ifEmpty { null },
        albums = searchedAlbums.ifEmpty { null },
        playlists = searchedPlaylists.ifEmpty { null }
    )
    if (pages.none {
            !it.songs.isNullOrEmpty() || !it.albums.isNullOrEmpty() ||
                !it.artists.isNullOrEmpty() || !it.playlists.isNullOrEmpty()
        }
    ) {
        return@withContext results.firstOrNull { it?.isFailure == true } ?: Result.success(null)
    }

    val artistWeights = mutableMapOf<String, Float>()
    profile.mostPlayed.forEachIndexed { index, song ->
        val weight = (3.0f - index * 0.1f).coerceAtLeast(1.0f)
        extractArtistTokens(song.artistsText).forEach { token ->
            artistWeights[token] = maxOf(artistWeights[token] ?: 0f, weight)
        }
    }
    profile.recentlyPlayed.forEachIndexed { index, song ->
        val weight = (2.8f - index * 0.15f).coerceAtLeast(1.0f)
        extractArtistTokens(song.artistsText).forEach { token ->
            artistWeights[token] = (artistWeights[token] ?: 0f) + weight
        }
    }
    profile.favorites.forEach { song ->
        extractArtistTokens(song.artistsText).forEach { token ->
            artistWeights[token] = (artistWeights[token] ?: 0f) + 2.0f
        }
    }
    profile.mostListenedAlbums.forEachIndexed { index, album ->
        val weight = (2.6f - index * 0.15f).coerceAtLeast(1.0f)
        extractArtistTokens(album.authorsText).forEach { token ->
            artistWeights[token] = (artistWeights[token] ?: 0f) + weight
        }
    }
    profile.recentSongs.forEach { song ->
        extractArtistTokens(song.artistsText).forEach { token ->
            artistWeights[token] = (artistWeights[token] ?: 0f) + 1.0f
        }
    }
    profile.bookmarkedArtistNames.forEach { token ->
        artistWeights[token] = (artistWeights[token] ?: 0f) + 3.0f
    }

    val topPlayedIds = profile.mostPlayed.take(5).mapTo(mutableSetOf(), Song::id)
    val albumTitleWeights = buildMap {
        profile.mostListenedAlbums.forEachIndexed { index, album ->
            album.title?.trim()?.lowercase()?.takeIf(String::isNotEmpty)?.let { title ->
                put(title, (2.4f - index * 0.15f).coerceAtLeast(1f))
            }
        }
    }
    val playlistTitleWeights = buildMap {
        profile.mostListenedPlaylists.forEachIndexed { index, playlist ->
            put(playlist.playlist.name.trim().lowercase(), (2.0f - index * 0.1f).coerceAtLeast(1f))
        }
        profile.directPlaylistTastes.forEachIndexed { index, playlist ->
            put(playlist.name.trim().lowercase(), (3.2f - index * 0.15f).coerceAtLeast(1f))
        }
    }

    fun scorePreferredTitle(title: String?, weights: Map<String, Float>): Float {
        val normalizedTitle = title?.trim()?.lowercase().orEmpty()
        if (normalizedTitle.isEmpty()) return 0f
        return weights.entries.maxOfOrNull { (preferredTitle, weight) ->
            if (preferredTitle.isNotEmpty() &&
                (normalizedTitle.contains(preferredTitle) || preferredTitle.contains(normalizedTitle))
            ) weight else 0f
        } ?: 0f
    }

    fun scoreAuthors(authors: List<Innertube.Info<*>>?): Float {
        if (authors.isNullOrEmpty()) return 0f
        var best = 0f
        for (author in authors) {
            for (token in extractArtistTokens(author.name)) {
                best = maxOf(best, artistWeights[token] ?: 0f)
            }
        }
        return best
    }

    val songEntries = linkedMapOf<String, Pair<Innertube.SongItem, Float>>()
    pages.forEach { page ->
        page.songs?.forEachIndexed { index, song ->
            val rankScore = 1.5f / (index + 1)
            val affinityScore = scoreAuthors(song.authors) * 0.35f
            val repeatPenalty = if (song.key in topPlayedIds) -1.0f else 0f
            val existing = songEntries[song.key]
            val newScore = (existing?.second ?: 0f) + 1.0f + rankScore + affinityScore + repeatPenalty
            songEntries[song.key] = (existing?.first ?: song) to newScore
        }
    }

    val albumEntries = linkedMapOf<String, Pair<Innertube.AlbumItem, Float>>()
    pages.forEach { page ->
        page.albums?.forEachIndexed { index, album ->
            val rankScore = 1.2f / (index + 1)
            val affinityScore = scoreAuthors(album.authors) * 0.35f +
                scorePreferredTitle(album.info?.name, albumTitleWeights)
            val existing = albumEntries[album.key]
            val newScore = (existing?.second ?: 0f) + 1.0f + rankScore + affinityScore
            albumEntries[album.key] = (existing?.first ?: album) to newScore
        }
    }

    val artistEntries = linkedMapOf<String, Pair<Innertube.ArtistItem, Float>>()
    pages.forEach { page ->
        page.artists?.forEachIndexed { index, artist ->
            val rankScore = 1.2f / (index + 1)
            val nameTokens = extractArtistTokens(artist.info?.name)
            val affinityScore = (nameTokens.maxOfOrNull { artistWeights[it] ?: 0f } ?: 0f) * 0.35f
            val existing = artistEntries[artist.key]
            val newScore = (existing?.second ?: 0f) + 1.0f + rankScore + affinityScore
            artistEntries[artist.key] = (existing?.first ?: artist) to newScore
        }
    }

    val playlistEntries = linkedMapOf<String, Pair<Innertube.PlaylistItem, Float>>()
    pages.forEach { page ->
        page.playlists?.forEachIndexed { index, playlist ->
            val rankScore = 1.2f / (index + 1)
            val ytmBonus = if (playlist.channel?.name == "YouTube Music") 0.5f else 0f
            val tasteScore = scorePreferredTitle(playlist.info?.name, playlistTitleWeights)
            val existing = playlistEntries[playlist.key]
            val newScore = (existing?.second ?: 0f) + 1.0f + rankScore + ytmBonus + tasteScore
            playlistEntries[playlist.key] = (existing?.first ?: playlist) to newScore
        }
    }

    Result.success(
        Innertube.RelatedPage(
            songs = songEntries.values.sortedByDescending { it.second }.map { it.first }.ifEmpty { null },
            albums = albumEntries.values.sortedByDescending { it.second }.map { it.first }.ifEmpty { null },
            artists = artistEntries.values.sortedByDescending { it.second }.map { it.first }.ifEmpty { null },
            playlists = playlistEntries.values.sortedByDescending { it.second }.map { it.first }.ifEmpty { null }
        )
    )
}
