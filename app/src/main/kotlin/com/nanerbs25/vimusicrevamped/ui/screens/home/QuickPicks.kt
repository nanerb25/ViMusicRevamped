package com.nanerbs25.vimusicrevamped.ui.screens.home

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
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
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.HomePageTopBar
import com.nanerbs25.vimusicrevamped.ui.components.themed.NonQueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.SectionHeader
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextPlaceholder
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable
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
import com.nanerbs25.vimusicrevamped.utils.SnapLayoutInfoProvider
import com.nanerbs25.vimusicrevamped.utils.align
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.asSuggested
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.forcePlay
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.isLandscape
import com.nanerbs25.vimusicrevamped.utils.playlistTasteNamePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTastePlayTimePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.playlistTasteSongPlayTimePreferencePrefix
import com.nanerbs25.vimusicrevamped.utils.preferences
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import com.nanerbs25.vimusicrevamped.utils.toast
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.models.Thumbnail
import it.vfsfitvnm.innertube.requests.song
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

private data class SpotifyShortcutTile(
    val key: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val isLikedSongs: Boolean = false,
    val showPlayIcon: Boolean = false,
    val onClick: () -> Unit
)

@SuppressLint("UnusedBoxWithConstraintsScope")
@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun QuickPicks(
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onFavoritesClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
) {
    val (colorPalette, typography) = LocalAppearance.current
    val context = LocalContext.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    var mostPlayed by persist<List<Song>?>("home/mostPlayed")
    var recentlyPlayed by persist<List<Song>?>("home/recentlyPlayed")
    var topAlbums by persist<List<Album>?>("home/topAlbums")
    var topPlaylists by persist<List<PlaylistPreview>?>("home/topPlaylists")
    var knownDurations by persist(
        tag = "home/knownDurations",
        initialValue = emptyMap<String, String>()
    )
    var fetchedDurations by persist(
        tag = "home/fetchedDurations",
        initialValue = emptyMap<String, String>()
    )
    var relatedPageResult by remember {
        mutableStateOf<Result<Innertube.RelatedPage?>?>(
            loadRelatedPageFromDisk(context)?.let { Result.success(it) }
        )
    }
    var seedSignature by persist<List<String>?>("home/relatedSeedSignature")
    var lastRefreshEpoch by persist<Int?>("home/lastRefreshEpoch")

    var refreshTrigger by remember { mutableIntStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }
    var playlistTasteRevision by remember { mutableIntStateOf(0) }
    var expandDailyDiscoveries by rememberSaveable { mutableStateOf(false) }

    val accentContentColor = remember(colorPalette.accent) {
        if (colorPalette.accent.luminance() > 0.5f) Color(0xFF121212) else Color.White
    }

    DisposableEffect(context) {
        val preferences = context.preferences
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key?.startsWith(playlistTastePlayTimePreferencePrefix) == true ||
                key?.startsWith(playlistTasteSongPlayTimePreferencePrefix) == true
            ) {
                playlistTasteRevision++
            }
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    var pullOffsetRaw by remember { mutableFloatStateOf(0f) }
    val pullOffsetAnim = remember { Animatable(0f) }
    val pullOffsetPx = if (pullOffsetAnim.isRunning) pullOffsetAnim.value else pullOffsetRaw
    val refreshThresholdPx = with(density) { 72.dp.toPx() }
    val maxPullPx = with(density) { 120.dp.toPx() }

    val scrollState = rememberScrollState()
    val quickPicksLazyGridState = rememberLazyGridState()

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
                val durations = buildMap {
                    recentLibrary.forEach { song ->
                        song.durationText?.takeIf { it.isNotBlank() && it != "0:00" }?.let {
                            put(song.id, it)
                        }
                    }
                    played.forEach { song ->
                        song.durationText?.takeIf { it.isNotBlank() && it != "0:00" }?.let {
                            putIfAbsent(song.id, it)
                        }
                    }
                    favorites.forEach { song ->
                        song.durationText?.takeIf { it.isNotBlank() && it != "0:00" }?.let {
                            putIfAbsent(song.id, it)
                        }
                    }
                }
                knownDurations = durations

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
                topAlbums = profile.mostListenedAlbums
                topPlaylists = profile.mostListenedPlaylists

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
                    val freshResult = fetchPersonalizedRelatedPage(seeds, profile)
                    relatedPageResult = freshResult
                    freshResult.getOrNull()?.let { freshPage ->
                        saveRelatedPageToDisk(context, freshPage)
                    }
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
            withContext(NonCancellable) {
                if (isRefreshing || pullOffsetRaw > 0f || pullOffsetAnim.value > 0f) {
                    isRefreshing = false
                    pullOffsetRaw = 0f
                    pullOffsetAnim.snapTo(0f)
                }
            }
        }
    }

    val pullToRefreshConnection = remember(scrollState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!isRefreshing && source == NestedScrollSource.UserInput && available.y < 0f && pullOffsetRaw > 0f) {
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
                if (!isRefreshing && source == NestedScrollSource.UserInput && available.y > 0f && scrollState.value == 0) {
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
                        pullOffsetRaw = refreshThresholdPx
                        pullOffsetAnim.snapTo(refreshThresholdPx)
                    } else {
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
    val related = relatedPageResult?.getOrNull()

    val deduplicatedRelatedSongs = remember(related?.songs, trending?.id) {
        related?.songs.orEmpty()
            .filterNot { it.key == trending?.id }
            .distinctBy { it.key }
    }

    val quickPickCount = remember(deduplicatedRelatedSongs, trending?.id) {
        val maxGridCount = if (trending == null) 20 else 19
        if (deduplicatedRelatedSongs.size in 7..maxGridCount) {
            (deduplicatedRelatedSongs.size - 5).coerceAtLeast(4)
        } else {
            maxGridCount
        }
    }

    val quickPickSongs = remember(deduplicatedRelatedSongs, quickPickCount) {
        deduplicatedRelatedSongs.take(quickPickCount)
    }

    val dailyDiscoverSongs = remember(deduplicatedRelatedSongs, quickPickSongs) {
        val alreadyShown = quickPickSongs.mapTo(mutableSetOf(), Innertube.SongItem::key)
        val remaining = deduplicatedRelatedSongs.filterNot { it.key in alreadyShown }
        if (remaining.isNotEmpty()) {
            remaining.take(12)
        } else {
            deduplicatedRelatedSongs.takeLast(minOf(6, deduplicatedRelatedSongs.size))
        }
    }

    val resolvedDurations = remember(knownDurations, fetchedDurations) {
        fetchedDurations + knownDurations
    }

    LaunchedEffect(quickPickSongs, dailyDiscoverSongs, knownDurations) {
        val missingIds = (quickPickSongs + dailyDiscoverSongs)
            .asSequence()
            .filter { it.durationText.isNullOrBlank() || it.durationText == "0:00" }
            .map { it.key }
            .filter { it.isNotBlank() && it !in knownDurations && it !in fetchedDurations }
            .distinct()
            .take(32)
            .toList()

        if (missingIds.isEmpty()) return@LaunchedEffect

        missingIds.chunked(4).forEach { batch ->
            val resolvedBatch = coroutineScope {
                batch.map { videoId ->
                    async {
                        val duration = Innertube.song(videoId)
                            ?.getOrNull()
                            ?.durationText
                            ?.trim()
                            ?.takeIf { it.isNotBlank() && it != "0:00" }
                        if (duration != null) videoId to duration else null
                    }
                }.awaitAll().filterNotNull().toMap()
            }
            if (resolvedBatch.isNotEmpty()) {
                fetchedDurations += resolvedBatch
            }
        }
    }

    val jumpBackInSongs = remember(mostPlayed, recentlyPlayed) {
        buildList {
            mostPlayed.orEmpty().take(6).forEach { add(it) }
            recentlyPlayed.orEmpty().take(6).forEach { recent ->
                if (none { it.id == recent.id }) add(recent)
            }
        }.take(10)
    }

    val songThumbnailSizeDp = Dimensions.thumbnails.song
    val songThumbnailSizePx = songThumbnailSizeDp.px
    val albumThumbnailSizeDp = 128.dp
    val albumThumbnailSizePx = albumThumbnailSizeDp.px
    val artistThumbnailSizeDp = 104.dp
    val artistThumbnailSizePx = artistThumbnailSizeDp.px
    val playlistThumbnailSizeDp = 128.dp
    val playlistThumbnailSizePx = playlistThumbnailSizeDp.px

    val endPaddingValues = windowInsets.only(WindowInsetsSides.End).asPaddingValues()
    val endInsetDp = endPaddingValues.calculateEndPadding(layoutDirection)

    val sectionTextModifier = Modifier
        .padding(horizontal = 16.dp)
        .padding(top = 20.dp, bottom = 8.dp)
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
            Spacer(modifier = Modifier.height(topInset + Dimensions.headerHeight + 8.dp))

            // Spotify 2x4 Quick-Access Shortcut Grid
            val shortcutTiles = remember(
                topAlbums,
                topPlaylists,
                jumpBackInSongs,
                related,
                onFavoritesClick
            ) {
                val radioPool = related?.songs.orEmpty()
                val maxLibraryTiles = if (radioPool.isNotEmpty()) 7 else 8

                val baseTiles = buildList {
                    add(
                        SpotifyShortcutTile(
                            key = "shortcut_liked",
                            title = "Liked Songs",
                            isLikedSongs = true,
                            onClick = onFavoritesClick
                        )
                    )

                    topPlaylists.orEmpty()
                        .filter { !it.playlist.browseId.isNullOrBlank() }
                        .take(2)
                        .forEach { preview ->
                            val browseId = preview.playlist.browseId.orEmpty()
                            add(
                                SpotifyShortcutTile(
                                    key = "shortcut_pl_${preview.playlist.id}",
                                    title = preview.playlist.name,
                                    thumbnailUrl = null,
                                    onClick = { onPlaylistClick(browseId) }
                                )
                            )
                        }

                    topAlbums.orEmpty()
                        .filter { it.id.isNotBlank() && !it.title.isNullOrBlank() }
                        .take(2)
                        .forEach { album ->
                            add(
                                SpotifyShortcutTile(
                                    key = "shortcut_alb_${album.id}",
                                    title = album.title.orEmpty(),
                                    thumbnailUrl = album.thumbnailUrl,
                                    onClick = { onAlbumClick(album.id) }
                                )
                            )
                        }

                    jumpBackInSongs.take(4).forEach { song ->
                        if (none { it.title.equals(song.title, ignoreCase = true) }) {
                            add(
                                SpotifyShortcutTile(
                                    key = "shortcut_song_${song.id}",
                                    title = song.title,
                                    thumbnailUrl = song.thumbnailUrl,
                                    onClick = {
                                        binder?.stopRadio()
                                        binder?.player?.forcePlay(song.asMediaItem)
                                        binder?.setupRadio(
                                            NavigationEndpoint.Endpoint.Watch(videoId = song.id)
                                        )
                                    }
                                )
                            )
                        }
                    }
                }.take(maxLibraryTiles)

                if (radioPool.isNotEmpty()) {
                    baseTiles + SpotifyShortcutTile(
                        key = "shortcut_daily_radio",
                        title = "Daily Radio",
                        thumbnailUrl = radioPool.firstOrNull()?.thumbnail?.url,
                        showPlayIcon = true,
                        onClick = {
                            val queue = radioPool.shuffled()
                                .take(20)
                                .map { it.asMediaItem.asSuggested().withPlayingFrom("daily_radio", "Daily Radio") }
                            if (queue.isNotEmpty()) {
                                binder?.stopRadio()
                                binder?.player?.forcePlayAtIndex(queue, 0)
                                context.toast("Playing Daily Radio")
                            }
                        }
                    )
                } else {
                    baseTiles
                }
            }

            if (shortcutTiles.isNotEmpty()) {
                SpotifyShortcutGrid(
                    tiles = shortcutTiles,
                    accentColor = colorPalette.accent,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .padding(endPaddingValues)
                )
            }

            related?.let { page ->
                val uniqueAlbums = remember(page.albums) {
                    page.albums.orEmpty().distinctBy { it.key }
                }
                val uniqueArtists = remember(page.artists) {
                    page.artists.orEmpty().distinctBy { it.key }
                }
                val uniquePlaylists = remember(page.playlists) {
                    page.playlists.orEmpty().distinctBy { it.key }
                }

                // 1. Quick Picks
                if (trending != null || quickPickSongs.isNotEmpty()) {
                    SectionHeader(
                        title = "Quick picks",
                        actionLabel = "Play all",
                        onAction = {
                            val queue = buildList {
                                trending?.let { add(it.asMediaItem.asSuggested()) }
                                addAll(quickPickSongs.map { it.asMediaItem.asSuggested() })
                            }.distinctBy { it.mediaId }
                            if (queue.isNotEmpty()) {
                                binder?.stopRadio()
                                binder?.player?.forcePlayAtIndex(queue, 0)
                            }
                        }
                    )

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
                                    itemInfoSpacing = 2.dp,
                                    trailingContent = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(
                                                painter = painterResource(R.drawable.star),
                                                contentDescription = null,
                                                colorFilter = ColorFilter.tint(colorPalette.accent),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .animatedClickable {
                                                        menuState.display {
                                                            NonQueuedMediaItemMenu(
                                                                onDismiss = menuState::hide,
                                                                mediaItem = song.asMediaItem,
                                                                onRemoveFromQuickPicks = {
                                                                    query { Database.clearEventsFor(song.id) }
                                                                }
                                                            )
                                                        }
                                                    }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ellipsis_horizontal),
                                                    contentDescription = "Options",
                                                    tint = colorPalette.textSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .animatedCombinedClickable(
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
                                        .animateItem()
                                        .width(itemInHorizontalGridWidth)
                                )
                            }
                        }

                        items(
                            items = quickPickSongs.distinctBy { it.key },
                            key = { "qp_${it.key}" }
                        ) { song ->
                            SongItem(
                                song = song,
                                thumbnailSizePx = songThumbnailSizePx,
                                thumbnailSizeDp = songThumbnailSizeDp,
                                itemInfoSpacing = 2.dp,
                                durationText = song.durationText ?: resolvedDurations[song.key],
                                trailingContent = {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .animatedClickable {
                                                menuState.display {
                                                    NonQueuedMediaItemMenu(
                                                        onDismiss = menuState::hide,
                                                        mediaItem = song.asMediaItem
                                                    )
                                                }
                                            }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ellipsis_horizontal),
                                            contentDescription = "Options",
                                            tint = colorPalette.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .animatedCombinedClickable(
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
                                    .animateItem()
                                    .width(itemInHorizontalGridWidth)
                            )
                        }
                    }
                }

                // 2. Your Daily Discoveries
                if (dailyDiscoverSongs.isNotEmpty()) {
                    SectionHeader(title = "Your daily discoveries")

                    SpotifyDailyDiscoveriesCard(
                        songs = dailyDiscoverSongs,
                        knownDurations = resolvedDurations,
                        expanded = expandDailyDiscoveries,
                        onToggleExpand = { expandDailyDiscoveries = !expandDailyDiscoveries },
                        songThumbnailSizeDp = songThumbnailSizeDp,
                        songThumbnailSizePx = songThumbnailSizePx,
                        accentContentColor = accentContentColor,
                        onPlayAll = { shuffled ->
                            val ordered = if (shuffled) dailyDiscoverSongs.shuffled() else dailyDiscoverSongs
                            val queue = ordered.map { it.asMediaItem.asSuggested().withPlayingFrom("daily_mix", "Daily Mix") }
                            if (queue.isNotEmpty()) {
                                binder?.stopRadio()
                                binder?.player?.forcePlayAtIndex(queue, 0)
                            }
                        },
                        onSongClick = { song ->
                            val mediaItem = song.asMediaItem.asSuggested().withPlayingFrom("daily_mix", "Daily Mix")
                            binder?.stopRadio()
                            binder?.player?.forcePlay(mediaItem)
                            binder?.setupRadio(
                                NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId)
                            )
                        },
                        onSongOptions = { song ->
                            menuState.display {
                                NonQueuedMediaItemMenu(
                                    onDismiss = menuState::hide,
                                    mediaItem = song.asMediaItem
                                )
                            }
                        },
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(endPaddingValues)
                    )
                }

                // 3. Jump Back In
                if (jumpBackInSongs.isNotEmpty()) {
                    SectionHeader(
                        title = "Jump back in",
                        actionLabel = "Play all",
                        onAction = {
                            val queue = jumpBackInSongs.map { it.asMediaItem }
                            binder?.stopRadio()
                            binder?.player?.forcePlayAtIndex(queue, 0)
                        }
                    )

                    LazyRow(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp + endInsetDp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = jumpBackInSongs.distinctBy { it.id },
                            key = { "jump_back_${it.id}" }
                        ) { song ->
                            SpotifyShelfTrackCard(
                                song = song,
                                onClick = {
                                    binder?.stopRadio()
                                    binder?.player?.forcePlay(song.asMediaItem)
                                    binder?.setupRadio(
                                        NavigationEndpoint.Endpoint.Watch(videoId = song.id)
                                    )
                                },
                                onLongClick = {
                                    menuState.display {
                                        NonQueuedMediaItemMenu(
                                            onDismiss = menuState::hide,
                                            mediaItem = song.asMediaItem,
                                            onRemoveFromQuickPicks = {
                                                query { Database.clearEventsFor(song.id) }
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                // 4. Albums For You
                if (uniqueAlbums.isNotEmpty()) {
                    SectionHeader(title = "Albums for you")

                    LazyRow(
                        contentPadding = endPaddingValues,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        items(
                            items = uniqueAlbums,
                            key = { "alb_${it.key}" }
                        ) { album ->
                            AlbumItem(
                                album = album,
                                thumbnailSizePx = albumThumbnailSizePx,
                                thumbnailSizeDp = albumThumbnailSizeDp,
                                alternative = true,
                                modifier = Modifier
                                    .animatedClickable(onClick = {
                                        val browseId = album.info?.endpoint?.browseId.orEmpty().ifBlank { album.key }
                                        if (browseId.isNotBlank()) onAlbumClick(browseId)
                                    })
                            )
                        }
                    }
                }

                // 5. Mixes & Playlists
                if (uniquePlaylists.isNotEmpty()) {
                    SectionHeader(title = "Mixes and playlists")

                    LazyRow(
                        contentPadding = endPaddingValues,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        items(
                            items = uniquePlaylists,
                            key = { "pl_${it.key}" }
                        ) { playlist ->
                            PlaylistItem(
                                playlist = playlist,
                                thumbnailSizePx = playlistThumbnailSizePx,
                                thumbnailSizeDp = playlistThumbnailSizeDp,
                                alternative = true,
                                modifier = Modifier
                                    .animatedClickable(onClick = {
                                        val browseId = playlist.info?.endpoint?.browseId.orEmpty().ifBlank { playlist.key }
                                        if (browseId.isNotBlank()) onPlaylistClick(browseId)
                                    })
                            )
                        }
                    }
                }

                // 6. Similar Artists
                if (uniqueArtists.isNotEmpty()) {
                    SectionHeader(title = "Similar artists")

                    LazyRow(
                        contentPadding = endPaddingValues,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        items(
                            items = uniqueArtists,
                            key = { "art_${it.key}" }
                        ) { artist ->
                            ArtistItem(
                                artist = artist,
                                thumbnailSizePx = artistThumbnailSizePx,
                                thumbnailSizeDp = artistThumbnailSizeDp,
                                alternative = true,
                                modifier = Modifier
                                    .animatedClickable(onClick = {
                                        val browseId = artist.info?.endpoint?.browseId.orEmpty().ifBlank { artist.key }
                                        if (browseId.isNotBlank()) onArtistClick(browseId)
                                    })
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            } ?: relatedPageResult?.exceptionOrNull()?.let {
                QuickPicksErrorCard(
                    accentContentColor = accentContentColor,
                    onRetry = {
                        relatedPageResult = null
                        isRefreshing = true
                        refreshTrigger++
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                )
            } ?: ShimmerHost {
                repeat(4) {
                    SongItemPlaceholder(
                        thumbnailSizeDp = songThumbnailSizeDp,
                    )
                }

                TextPlaceholder(modifier = sectionTextModifier)

                Row(modifier = Modifier.padding(start = 8.dp)) {
                    repeat(2) {
                        AlbumItemPlaceholder(
                            thumbnailSizeDp = albumThumbnailSizeDp,
                            alternative = true
                        )
                    }
                }

                TextPlaceholder(modifier = sectionTextModifier)

                Row(modifier = Modifier.padding(start = 8.dp)) {
                    repeat(2) {
                        ArtistItemPlaceholder(
                            thumbnailSizeDp = albumThumbnailSizeDp,
                            alternative = true
                        )
                    }
                }

                TextPlaceholder(modifier = sectionTextModifier)

                Row(modifier = Modifier.padding(start = 8.dp)) {
                    repeat(2) {
                        PlaylistItemPlaceholder(
                            thumbnailSizeDp = albumThumbnailSizeDp,
                            alternative = true
                        )
                    }
                }
            }
        }

        HomePageTopBar(
            title = "Home",
            actions = {
                HeaderIconButton(
                    icon = R.drawable.search,
                    color = colorPalette.text,
                    onClick = onSearchClick
                )
                HeaderIconButton(
                    icon = R.drawable.settings,
                    color = colorPalette.text,
                    onClick = onSettingsClick
                )
            },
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
                    .padding(top = (topInset + Dimensions.headerHeight - 16.dp).coerceAtLeast(0.dp))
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
    }
}

@Composable
private fun SpotifyShortcutGrid(
    tiles: List<SpotifyShortcutTile>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val tileShape = RoundedCornerShape(6.dp)
    val thumbPx = 54.dp.px
    val rows = remember(tiles) { tiles.chunked(2) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        rows.forEach { rowTiles ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowTiles.forEach { tile ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(tileShape)
                            .background(colorPalette.background1)
                            .animatedClickable(onClick = tile.onClick)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .background(
                                    if (tile.isLikedSongs) {
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFF450AF5),
                                                Color(0xFF8E8EE5)
                                            )
                                        )
                                    } else {
                                        Brush.linearGradient(
                                            colors = listOf(
                                                colorPalette.background2,
                                                colorPalette.background2
                                            )
                                        )
                                    }
                                )
                        ) {
                            when {
                                tile.isLikedSongs -> {
                                    Image(
                                        painter = painterResource(R.drawable.heart),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(Color.White),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                !tile.thumbnailUrl.isNullOrBlank() -> {
                                    AsyncImage(
                                        model = tile.thumbnailUrl.thumbnail(thumbPx),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                else -> {
                                    Image(
                                        painter = painterResource(R.drawable.musical_notes),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        BasicText(
                            text = tile.title,
                            style = typography.xxs.semiBold.color(colorPalette.text),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                        )

                        if (tile.showPlayIcon) {
                            Image(
                                painter = painterResource(R.drawable.play),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(accentColor),
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(14.dp)
                            )
                        }
                    }
                }

                if (rowTiles.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@ExperimentalFoundationApi
@Composable
private fun SpotifyDailyDiscoveriesCard(
    songs: List<Innertube.SongItem>,
    knownDurations: Map<String, String>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    songThumbnailSizeDp: Dp,
    songThumbnailSizePx: Int,
    accentContentColor: Color,
    onPlayAll: (shuffled: Boolean) -> Unit,
    onSongClick: (Innertube.SongItem) -> Unit,
    onSongOptions: (Innertube.SongItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val cardShape = RoundedCornerShape(16.dp)
    val collageSongs = remember(songs) { songs.take(4) }
    val initialSongs = remember(songs) { songs.take(4) }
    val remainingSongs = remember(songs) { if (songs.size > 4) songs.drop(4) else emptyList() }
    val featuredArtists = remember(songs) {
        songs.mapNotNull { song ->
            song.authors?.firstOrNull()?.name?.takeIf { it.isNotBlank() }
        }
            .distinct()
            .take(3)
            .joinToString(", ")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colorPalette.background1)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colorPalette.accent.copy(alpha = 0.24f),
                            colorPalette.background1
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colorPalette.background2)
                ) {
                    if (collageSongs.isNotEmpty()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(modifier = Modifier.weight(1f)) {
                                for (i in 0..1) {
                                    val item = collageSongs[i % collageSongs.size]
                                    AsyncImage(
                                        model = item.thumbnail?.size(120),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                            Row(modifier = Modifier.weight(1f)) {
                                for (i in 2..3) {
                                    val item = collageSongs[i % collageSongs.size]
                                    AsyncImage(
                                        model = item.thumbnail?.size(120),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BasicText(
                        text = "Daily Mix",
                        style = typography.s.bold.color(colorPalette.text),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (featuredArtists.isNotBlank()) {
                        BasicText(
                            text = featuredArtists,
                            style = typography.xs.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colorPalette.background2)
                        .animatedClickable(onClick = { onPlayAll(true) })
                ) {
                    Image(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = "Shuffle",
                        colorFilter = ColorFilter.tint(colorPalette.text),
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colorPalette.accent)
                        .animatedClickable(onClick = { onPlayAll(false) })
                ) {
                    Image(
                        painter = painterResource(R.drawable.play),
                        contentDescription = "Play mix",
                        colorFilter = ColorFilter.tint(accentContentColor),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(300, easing = FastOutSlowInEasing))
        ) {
            initialSongs.forEach { song ->
                SongItem(
                    song = song,
                    thumbnailSizePx = songThumbnailSizePx,
                    thumbnailSizeDp = songThumbnailSizeDp,
                    itemInfoSpacing = 2.dp,
                    durationText = song.durationText ?: knownDurations[song.key],
                    trailingContent = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .animatedClickable(onClick = { onSongOptions(song) })
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ellipsis_horizontal),
                                contentDescription = "Options",
                                tint = colorPalette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .animatedCombinedClickable(
                            onClick = { onSongClick(song) },
                            onLongClick = { onSongOptions(song) }
                        )
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(animationSpec = tween(250)) + expandVertically(animationSpec = tween(250)),
                exit = fadeOut(animationSpec = tween(200)) + shrinkVertically(animationSpec = tween(200))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    remainingSongs.forEach { song ->
                        SongItem(
                            song = song,
                            thumbnailSizePx = songThumbnailSizePx,
                            thumbnailSizeDp = songThumbnailSizeDp,
                            itemInfoSpacing = 2.dp,
                            durationText = song.durationText ?: knownDurations[song.key],
                            trailingContent = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .animatedClickable(onClick = { onSongOptions(song) })
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ellipsis_horizontal),
                                        contentDescription = "Options",
                                        tint = colorPalette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .animatedCombinedClickable(
                                    onClick = { onSongClick(song) },
                                    onLongClick = { onSongOptions(song) }
                                )
                        )
                    }
                }
            }
        }

        if (songs.size > 4) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .animatedClickable(onClick = onToggleExpand)
                    .padding(vertical = 10.dp)
            ) {
                BasicText(
                    text = if (expanded) "Show less" else "Show more",
                    style = typography.xxs.semiBold.color(colorPalette.textSecondary)
                )
            }
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@ExperimentalFoundationApi
@Composable
private fun SpotifyShelfTrackCard(
    song: Song,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val thumbPx = 128.dp.px

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .width(128.dp)
            .animatedCombinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .size(128.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colorPalette.background1)
        ) {
            AsyncImage(
                model = song.thumbnailUrl.thumbnail(thumbPx),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(
                text = song.title,
                style = typography.xs.semiBold.color(colorPalette.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val artist = song.artistsText.orEmpty()
            if (artist.isNotBlank()) {
                BasicText(
                    text = artist,
                    style = typography.xxs.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickPicksErrorCard(
    accentContentColor: Color,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colorPalette.background1)
            .padding(24.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.alert_circle),
            contentDescription = null,
            tint = colorPalette.textSecondary,
            modifier = Modifier.size(32.dp)
        )
        BasicText(
            text = "Couldn't load recommendations",
            style = typography.s.semiBold.color(colorPalette.text).align(TextAlign.Center)
        )
        FilledTonalButton(
            onClick = onRetry,
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colorPalette.accent,
                contentColor = accentContentColor
            )
        ) {
            Text(
                text = "Retry",
                style = typography.xs.semiBold
            )
        }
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

@Serializable
private data class DiskCachedRelatedPage(
    val songs: List<DiskSongItem> = emptyList(),
    val albums: List<DiskAlbumItem> = emptyList(),
    val artists: List<DiskArtistItem> = emptyList(),
    val playlists: List<DiskPlaylistItem> = emptyList()
)

@Serializable
private data class DiskSongItem(
    val videoId: String,
    val title: String,
    val artistsText: String? = null,
    val durationText: String? = null,
    val thumbnailUrl: String? = null,
    val explicit: Boolean = false
)

@Serializable
private data class DiskAlbumItem(
    val browseId: String,
    val title: String,
    val authorsText: String? = null,
    val year: String? = null,
    val thumbnailUrl: String? = null
)

@Serializable
private data class DiskArtistItem(
    val browseId: String,
    val title: String,
    val subscribersCountText: String? = null,
    val thumbnailUrl: String? = null
)

@Serializable
private data class DiskPlaylistItem(
    val browseId: String,
    val title: String,
    val channelName: String? = null,
    val songCount: Int? = null,
    val thumbnailUrl: String? = null
)

private fun Innertube.RelatedPage.toDiskCache(): DiskCachedRelatedPage {
    return DiskCachedRelatedPage(
        songs = songs.orEmpty().mapNotNull { song ->
            val videoId = song.info?.endpoint?.videoId ?: return@mapNotNull null
            DiskSongItem(
                videoId = videoId,
                title = song.info?.name.orEmpty(),
                artistsText = song.authors?.joinToString(", ") { it.name.orEmpty() },
                durationText = song.durationText,
                thumbnailUrl = song.thumbnail?.url,
                explicit = song.explicit
            )
        },
        albums = albums.orEmpty().mapNotNull { album ->
            val browseId = album.info?.endpoint?.browseId ?: return@mapNotNull null
            DiskAlbumItem(
                browseId = browseId,
                title = album.info?.name.orEmpty(),
                authorsText = album.authors?.joinToString(", ") { it.name.orEmpty() },
                year = album.year,
                thumbnailUrl = album.thumbnail?.url
            )
        },
        artists = artists.orEmpty().mapNotNull { artist ->
            val browseId = artist.info?.endpoint?.browseId ?: return@mapNotNull null
            DiskArtistItem(
                browseId = browseId,
                title = artist.info?.name.orEmpty(),
                subscribersCountText = artist.subscribersCountText,
                thumbnailUrl = artist.thumbnail?.url
            )
        },
        playlists = playlists.orEmpty().mapNotNull { playlist ->
            val browseId = playlist.info?.endpoint?.browseId ?: return@mapNotNull null
            DiskPlaylistItem(
                browseId = browseId,
                title = playlist.info?.name.orEmpty(),
                channelName = playlist.channel?.name,
                songCount = playlist.songCount,
                thumbnailUrl = playlist.thumbnail?.url
            )
        }
    )
}

private fun DiskCachedRelatedPage.toRelatedPage(): Innertube.RelatedPage {
    return Innertube.RelatedPage(
        songs = songs.map { song ->
            Innertube.SongItem(
                info = Innertube.Info(
                    name = song.title,
                    endpoint = NavigationEndpoint.Endpoint.Watch(videoId = song.videoId)
                ),
                authors = song.artistsText?.split(",")?.map { name ->
                    Innertube.Info<NavigationEndpoint.Endpoint.Browse>(
                        name = name.trim(),
                        endpoint = null
                    )
                },
                album = null,
                durationText = song.durationText,
                explicit = song.explicit,
                thumbnail = song.thumbnailUrl?.let { url -> Thumbnail(url = url, width = 512, height = 512) }
            )
        },
        albums = albums.map { album ->
            Innertube.AlbumItem(
                info = Innertube.Info(
                    name = album.title,
                    endpoint = NavigationEndpoint.Endpoint.Browse(browseId = album.browseId)
                ),
                authors = album.authorsText?.split(",")?.map { name ->
                    Innertube.Info<NavigationEndpoint.Endpoint.Browse>(
                        name = name.trim(),
                        endpoint = null
                    )
                },
                year = album.year,
                thumbnail = album.thumbnailUrl?.let { url -> Thumbnail(url = url, width = 512, height = 512) }
            )
        },
        artists = artists.map { artist ->
            Innertube.ArtistItem(
                info = Innertube.Info(
                    name = artist.title,
                    endpoint = NavigationEndpoint.Endpoint.Browse(browseId = artist.browseId)
                ),
                subscribersCountText = artist.subscribersCountText,
                thumbnail = artist.thumbnailUrl?.let { url -> Thumbnail(url = url, width = 512, height = 512) }
            )
        },
        playlists = playlists.map { playlist ->
            Innertube.PlaylistItem(
                info = Innertube.Info(
                    name = playlist.title,
                    endpoint = NavigationEndpoint.Endpoint.Browse(browseId = playlist.browseId)
                ),
                channel = playlist.channelName?.let { name ->
                    Innertube.Info<NavigationEndpoint.Endpoint.Browse>(
                        name = name,
                        endpoint = null
                    )
                },
                songCount = playlist.songCount,
                thumbnail = playlist.thumbnailUrl?.let { url -> Thumbnail(url = url, width = 512, height = 512) }
            )
        }
    )
}

private fun saveRelatedPageToDisk(context: Context, page: Innertube.RelatedPage) {
    runCatching {
        val file = context.filesDir.resolve("cache/quick_picks_v2.json")
        file.parentFile?.mkdirs()
        val jsonString = Json.encodeToString(page.toDiskCache())
        file.writeText(jsonString)
    }
}

private fun loadRelatedPageFromDisk(context: Context): Innertube.RelatedPage? {
    return runCatching {
        val file = context.filesDir.resolve("cache/quick_picks_v2.json")
        if (!file.exists()) return null
        val jsonString = file.readText()
        val diskCache = Json.decodeFromString<DiskCachedRelatedPage>(jsonString)
        diskCache.toRelatedPage()
    }.getOrNull()
}