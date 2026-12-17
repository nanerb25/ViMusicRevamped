@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "TYPEALIAS_EXPANSION_DEPRECATION")

package com.nanerbs25.vimusicrevamped.ui.screens.artist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.Artist
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.MusicBars
import com.nanerbs25.vimusicrevamped.ui.components.ShimmerHost
import com.nanerbs25.vimusicrevamped.ui.components.themed.NonQueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.SectionHeader
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextPlaceholder
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.items.SongItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.onOverlay
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.forcePlay
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.forcePlayFromBeginning
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.NavigationEndpoint

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun ArtistOverview(
    artist: Artist?,
    youtubeArtistPage: Innertube.ArtistPage?,
    onViewAllSongsClick: () -> Unit,
    onViewAllAlbumsClick: () -> Unit,
    onViewAllSinglesClick: () -> Unit,
    onAlbumClick: (String) -> Unit,
    browseId: String = artist?.id.orEmpty(),
    atmosphericColor: Color = LocalAppearance.current.colorPalette.accent,
    @Suppress("UNUSED_PARAMETER") topBarPadding: Dp = 0.dp,
    selectedTabIndex: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    onCollapseProgressChanged: (Float) -> Unit = {},
    onTabsPinnedChanged: (Boolean) -> Unit = {},
    onBookmarkClick: (() -> Unit)? = null,
    onViewLibraryClick: () -> Unit = { onTabSelected(4) },
    @Suppress("UNUSED_PARAMETER") expandedHeaderHeight: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") headerContent: @Composable (textButton: (@Composable () -> Unit)?) -> Unit = {},
) {
    val (colorPalette, typography) = LocalAppearance.current
    val thumbnailShape = LocalAppearance.current.thumbnailShape
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val density = LocalDensity.current

    var localSongs by persist<List<Song>?>("artist/$browseId/localSongs")
    LaunchedEffect(browseId) {
        if (browseId.isNotBlank()) {
            Database.artistSongs(browseId).collect { localSongs = it }
        }
    }

    var currentMediaId by remember(binder) {
        mutableStateOf(binder?.player?.currentMediaItem?.mediaId)
    }
    var shouldBePlaying by remember(binder) {
        mutableStateOf(binder?.player?.shouldBePlaying == true)
    }

    binder?.player?.DisposableListener {
        object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentMediaId = mediaItem?.mediaId
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
            }
        }
    }

    val songThumbnailSizeDp = Dimensions.thumbnails.song
    val songThumbnailSizePx = songThumbnailSizeDp.px
    val releaseThumbnailSizeDp = 72.dp

    val endPaddingValues = windowInsets.only(WindowInsetsSides.End).asPaddingValues()
    val bottomInset = windowInsets.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()

    val sectionTextModifier = Modifier
        .padding(horizontal = 16.dp)
        .padding(top = 24.dp, bottom = 8.dp)

    val scrollState = rememberScrollState()
    val bannerHeightDp = 310.dp
    val collapseRangePx = with(density) { (bannerHeightDp - 48.dp).toPx() }
    val tabsPinThresholdPx = with(density) { 355.dp.toPx() }

    val collapseProgress by remember {
        derivedStateOf {
            (scrollState.value / collapseRangePx).coerceIn(0f, 1f)
        }
    }
    val areTabsPinned by remember {
        derivedStateOf {
            scrollState.value >= tabsPinThresholdPx
        }
    }

    LaunchedEffect(collapseProgress) {
        onCollapseProgressChanged(collapseProgress)
    }

    LaunchedEffect(areTabsPinned) {
        onTabsPinnedChanged(areTabsPinned)
    }

    val artistDisplayName = artist?.name ?: youtubeArtistPage?.name ?: "Artist"
    val artistPortraitUrl = youtubeArtistPage?.thumbnail?.url ?: artist?.thumbnailUrl
    val isFollowing = artist?.bookmarkedAt != null

    val topSongs = youtubeArtistPage?.songs.orEmpty()
    val latestReleaseCoverUrl = remember(youtubeArtistPage) {
        youtubeArtistPage?.singles?.firstOrNull()?.thumbnail?.url
            ?: youtubeArtistPage?.albums?.firstOrNull()?.thumbnail?.url
            ?: artistPortraitUrl
    }

    val popularReleases = remember(youtubeArtistPage) {
        val combined = buildList {
            youtubeArtistPage?.albums?.forEach { add(it to "Album") }
            youtubeArtistPage?.singles?.forEach { add(it to "Single") }
        }
        combined.take(4)
    }

    val isArtistPlaying by remember(topSongs, currentMediaId, shouldBePlaying) {
        derivedStateOf {
            shouldBePlaying && currentMediaId != null && topSongs.any { it.key == currentMediaId }
        }
    }

    val musicBarsTransition = updateTransition(
        targetState = currentMediaId,
        label = "artistOverviewPlayingBars"
    )

    val radioEndpoint = youtubeArtistPage?.radioEndpoint
    val shuffleEndpoint = youtubeArtistPage?.shuffleEndpoint

    var isBioExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .background(colorPalette.background0)
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = bottomInset + 32.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeightDp)
        ) {
            if (artistPortraitUrl != null) {
                AsyncImage(
                    model = artistPortraitUrl,
                    contentDescription = artistDisplayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(atmosphericColor.copy(alpha = 0.45f))
                ) {
                    Image(
                        painter = painterResource(R.drawable.person),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.55f)),
                        modifier = Modifier.size(88.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.25f),
                            0.42f to Color.Transparent,
                            0.74f to Color.Black.copy(alpha = 0.58f),
                            1.0f to colorPalette.background0
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                BasicText(
                    text = artistDisplayName,
                    style = typography.xxl.bold.color(Color.White).copy(
                        fontSize = 36.sp,
                        lineHeight = 40.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isFollowing) {
                                colorPalette.accent.copy(alpha = 0.14f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isFollowing) {
                                colorPalette.accent
                            } else {
                                colorPalette.textSecondary.copy(alpha = 0.55f)
                            },
                            shape = CircleShape
                        )
                        .animatedClickable {
                            if (onBookmarkClick != null) {
                                onBookmarkClick()
                            } else {
                                val bookmarkedAt =
                                    if (artist?.bookmarkedAt == null) System.currentTimeMillis() else null
                                query {
                                    artist?.copy(bookmarkedAt = bookmarkedAt)?.let(Database::update)
                                }
                            }
                        }
                        .padding(horizontal = 16.dp)
                ) {
                    BasicText(
                        text = if (isFollowing) "Added" else "Add",
                        style = typography.xs.semiBold.color(
                            if (isFollowing) colorPalette.accent else colorPalette.text
                        )
                    )
                }

                if (radioEndpoint != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(
                                1.dp,
                                colorPalette.textSecondary.copy(alpha = 0.45f),
                                CircleShape
                            )
                            .animatedClickable {
                                binder?.stopRadio()
                                binder?.playRadio(radioEndpoint)
                            }
                    ) {
                        Image(
                            painter = painterResource(R.drawable.radio),
                            contentDescription = "Artist radio",
                            colorFilter = ColorFilter.tint(colorPalette.text),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .animatedClickable {
                            when {
                                shuffleEndpoint != null -> {
                                    binder?.stopRadio()
                                    binder?.playRadio(shuffleEndpoint)
                                }
                                topSongs.isNotEmpty() -> {
                                    val items = topSongs.map {
                                        it.asMediaItem.withPlayingFrom("artist", artistDisplayName)
                                    }
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayFromBeginning(items.shuffled())
                                }
                                radioEndpoint != null -> {
                                    binder?.stopRadio()
                                    binder?.playRadio(radioEndpoint)
                                }
                            }
                        }
                ) {
                    Image(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = "Shuffle artist",
                        colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(colorPalette.accent)
                        .animatedClickable {
                            if (isArtistPlaying) {
                                binder?.player?.pause()
                            } else if (currentMediaId != null && topSongs.any { it.key == currentMediaId }) {
                                binder?.player?.play()
                            } else if (topSongs.isNotEmpty()) {
                                val items = topSongs.map {
                                    it.asMediaItem.withPlayingFrom("artist", artistDisplayName)
                                }
                                binder?.stopRadio()
                                binder?.player?.forcePlayFromBeginning(items)
                            } else {
                                (radioEndpoint ?: shuffleEndpoint)?.let { endpoint ->
                                    binder?.stopRadio()
                                    binder?.playRadio(endpoint)
                                }
                            }
                        }
                ) {
                    Image(
                        painter = painterResource(
                            if (isArtistPlaying) R.drawable.pause else R.drawable.play
                        ),
                        contentDescription = if (isArtistPlaying) "Pause" else "Play",
                        colorFilter = ColorFilter.tint(colorPalette.onAccent),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        ArtistUnderlineTabRow(
            selectedTabIndex = selectedTabIndex,
            onTabSelected = onTabSelected,
            modifier = Modifier.graphicsLayer {
                alpha = if (areTabsPinned) 0f else 1f
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        val savedCount = localSongs?.size ?: 0
        if (savedCount > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animatedClickable(onClick = onViewLibraryClick)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Box(modifier = Modifier.size(46.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(colorPalette.background2)
                    ) {
                        if (artistPortraitUrl != null) {
                            AsyncImage(
                                model = artistPortraitUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.person),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colorPalette.textDisabled),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(colorPalette.accent)
                            .border(1.5.dp, colorPalette.background0, CircleShape)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.heart),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colorPalette.onAccent),
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BasicText(
                        text = "Liked songs",
                        style = typography.s.bold.color(colorPalette.text),
                        maxLines = 1
                    )
                    BasicText(
                        text = if (savedCount == 1) {
                            "1 song • $artistDisplayName"
                        } else {
                            "$savedCount songs • $artistDisplayName"
                        },
                        style = typography.xs.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Image(
                    painter = painterResource(R.drawable.chevron_forward),
                    contentDescription = "Open library",
                    colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (youtubeArtistPage != null) {
            youtubeArtistPage.songs?.let { songs ->
                SectionHeader(
                    title = "Popular",
                    modifier = Modifier.padding(endPaddingValues)
                )

                songs.take(5).forEachIndexed { index, song ->
                    val isPlayingThisSong = currentMediaId == song.key

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isPlayingThisSong) {
                                    colorPalette.accent.copy(alpha = 0.08f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .animatedCombinedClickable(
                                onLongClick = {
                                    menuState.display {
                                        NonQueuedMediaItemMenu(
                                            onDismiss = menuState::hide,
                                            mediaItem = song.asMediaItem,
                                        )
                                    }
                                },
                                onClick = {
                                    if (isPlayingThisSong) {
                                        if (shouldBePlaying) {
                                            binder?.player?.pause()
                                        } else {
                                            binder?.player?.play()
                                        }
                                    } else {
                                        val mediaItems = topSongs.map {
                                            it.asMediaItem.withPlayingFrom("artist", artistDisplayName)
                                        }
                                        val songIndex = topSongs.indexOf(song)
                                        if (mediaItems.isNotEmpty() && songIndex != -1) {
                                            binder?.stopRadio()
                                            binder?.player?.forcePlayAtIndex(mediaItems, songIndex)
                                        } else {
                                            val mediaItem = song.asMediaItem
                                                .withPlayingFrom("artist", artistDisplayName)
                                            binder?.stopRadio()
                                            binder?.player?.forcePlay(mediaItem)
                                            binder?.setupRadio(
                                                NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId)
                                            )
                                        }
                                    }
                                }
                            )
                            .padding(start = 16.dp)
                            .padding(endPaddingValues)
                    ) {
                        BasicText(
                            text = "${index + 1}",
                            style = typography.xs.bold.color(
                                if (isPlayingThisSong) colorPalette.accent else colorPalette.textSecondary
                            ),
                            modifier = Modifier.width(24.dp)
                        )

                        SongItem(
                            song = song,
                            thumbnailSizeDp = songThumbnailSizeDp,
                            thumbnailSizePx = songThumbnailSizePx,
                            onThumbnailContent = {
                                musicBarsTransition.AnimatedVisibility(
                                    visible = { it == song.key },
                                    enter = fadeIn(tween(400)),
                                    exit = fadeOut(tween(400))
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .background(
                                                color = Color.Black.copy(alpha = 0.5f),
                                                shape = thumbnailShape
                                            )
                                            .size(Dimensions.thumbnails.song)
                                    ) {
                                        if (shouldBePlaying) {
                                            MusicBars(
                                                color = colorPalette.accent,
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
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (youtubeArtistPage.songsEndpoint != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .height(34.dp)
                            .clip(CircleShape)
                            .border(
                                1.dp,
                                colorPalette.textSecondary.copy(alpha = 0.45f),
                                CircleShape
                            )
                            .animatedClickable(onClick = onViewAllSongsClick)
                            .padding(horizontal = 20.dp)
                    ) {
                        BasicText(
                            text = "See more",
                            style = typography.xs.semiBold.color(colorPalette.text)
                        )
                    }
                }
            }

            if (popularReleases.isNotEmpty()) {
                SectionHeader(
                    title = "Popular releases",
                    actionLabel = if (youtubeArtistPage.albumsEndpoint != null) "Show all" else null,
                    onAction = if (youtubeArtistPage.albumsEndpoint != null) onViewAllAlbumsClick else null,
                    modifier = Modifier.padding(endPaddingValues)
                )

                popularReleases.forEach { (albumItem, releaseType) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animatedClickable {
                                val targetId = albumItem.info?.endpoint?.browseId.orEmpty()
                                    .ifBlank { albumItem.key }
                                if (targetId.isNotBlank()) onAlbumClick(targetId)
                            }
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .padding(endPaddingValues)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(releaseThumbnailSizeDp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colorPalette.background2)
                        ) {
                            AsyncImage(
                                model = albumItem.thumbnail?.url,
                                contentDescription = albumItem.info?.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            BasicText(
                                text = albumItem.info?.name.orEmpty(),
                                style = typography.s.semiBold.color(colorPalette.text),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            val yearText = albumItem.year?.takeIf { it.isNotBlank() }
                            val subtitle = if (yearText != null) {
                                "$releaseType • $yearText"
                            } else {
                                releaseType
                            }

                            BasicText(
                                text = subtitle,
                                style = typography.xs.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (youtubeArtistPage.albumsEndpoint != null || youtubeArtistPage.singlesEndpoint != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .height(34.dp)
                            .clip(CircleShape)
                            .border(
                                1.dp,
                                colorPalette.textSecondary.copy(alpha = 0.45f),
                                CircleShape
                            )
                            .animatedClickable {
                                if (youtubeArtistPage.albumsEndpoint != null) {
                                    onViewAllAlbumsClick()
                                } else {
                                    onViewAllSinglesClick()
                                }
                            }
                            .padding(horizontal = 20.dp)
                    ) {
                        BasicText(
                            text = "See discography",
                            style = typography.xs.semiBold.color(colorPalette.text)
                        )
                    }
                }
            }

            youtubeArtistPage.description?.takeIf { it.isNotBlank() }?.let { description ->
                val attributionsIndex = description.lastIndexOf("\n\nFrom Wikipedia")
                val cleanDescription = if (attributionsIndex == -1) {
                    description.trim()
                } else {
                    description.substring(0, attributionsIndex).trim()
                }

                SectionHeader(
                    title = "About",
                    modifier = Modifier.padding(endPaddingValues)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorPalette.background2.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .padding(endPaddingValues)
                        .animatedClickable { isBioExpanded = !isBioExpanded }
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (artistPortraitUrl != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                            ) {
                                AsyncImage(
                                    model = artistPortraitUrl,
                                    contentDescription = artistDisplayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.45f to Color.Transparent,
                                                1.0f to colorPalette.background2
                                            )
                                        )
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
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
                                        text = artistDisplayName,
                                        style = typography.m.bold.color(colorPalette.text),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    BasicText(
                                        text = "Artist",
                                        style = typography.xs.secondary
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(CircleShape)
                                        .border(
                                            1.dp,
                                            if (isFollowing) {
                                                colorPalette.accent
                                            } else {
                                                colorPalette.textSecondary.copy(alpha = 0.55f)
                                            },
                                            CircleShape
                                        )
                                        .animatedClickable {
                                            if (onBookmarkClick != null) {
                                                onBookmarkClick()
                                            } else {
                                                val bookmarkedAt =
                                                    if (artist?.bookmarkedAt == null) System.currentTimeMillis() else null
                                                query {
                                                    artist?.copy(bookmarkedAt = bookmarkedAt)?.let(Database::update)
                                                }
                                            }
                                        }
                                        .padding(horizontal = 14.dp)
                                ) {
                                    BasicText(
                                        text = if (isFollowing) "Following" else "Follow",
                                        style = typography.xs.semiBold.color(
                                            if (isFollowing) colorPalette.accent else colorPalette.text
                                        )
                                    )
                                }
                            }

                            BasicText(
                                text = cleanDescription,
                                style = typography.xs.secondary,
                                maxLines = if (isBioExpanded) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis
                            )

                            BasicText(
                                text = if (isBioExpanded) "Show less" else "see more",
                                style = typography.xs.bold.color(colorPalette.text)
                            )
                        }
                    }
                }
            }
        } else {
            ShimmerHost {
                TextPlaceholder(modifier = sectionTextModifier)

                repeat(5) {
                    SongItemPlaceholder(
                        thumbnailSizeDp = songThumbnailSizeDp,
                    )
                }

                repeat(2) {
                    TextPlaceholder(modifier = sectionTextModifier)

                    Row {
                        repeat(2) {
                            AlbumItemPlaceholder(
                                thumbnailSizeDp = releaseThumbnailSizeDp,
                                alternative = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ArtistUnderlineTabRow(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val density = LocalDensity.current
    val tabs = remember {
        listOf("Overview", "Songs", "Albums", "Singles", "Library")
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp)
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = selectedTabIndex == index
            var labelWidthDp by remember { mutableStateOf(28.dp) }

            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier
                    .animatedClickable { onTabSelected(index) }
                    .padding(top = 4.dp)
            ) {
                BasicText(
                    text = title,
                    style = if (isSelected) {
                        typography.s.bold.color(colorPalette.text)
                    } else {
                        typography.s.secondary
                    },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        labelWidthDp = with(density) { coords.size.width.toDp() }
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .width(labelWidthDp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(if (isSelected) colorPalette.accent else Color.Transparent)
                )
            }
        }
    }
}

