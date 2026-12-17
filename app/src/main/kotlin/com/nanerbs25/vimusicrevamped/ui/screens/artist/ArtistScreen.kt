@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "TYPEALIAS_EXPANSION_DEPRECATION")

package com.nanerbs25.vimusicrevamped.ui.screens.artist

import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteMode
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteName
import com.nanerbs25.vimusicrevamped.models.Artist
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.NonQueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.adaptiveThumbnailContent
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItem
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.items.SongItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.screens.albumRoute
import com.nanerbs25.vimusicrevamped.ui.screens.searchresult.ItemsPage
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.colorPaletteOf
import com.nanerbs25.vimusicrevamped.ui.styling.dynamicColorPaletteOf
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.artistScreenTabIndexKey
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.colorPaletteModeKey
import com.nanerbs25.vimusicrevamped.utils.colorPaletteNameKey
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import it.vfsfitvnm.compose.persist.PersistMapCleanup
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.artistPage
import it.vfsfitvnm.innertube.requests.itemsPage
import it.vfsfitvnm.innertube.requests.itemsPageContinuation
import it.vfsfitvnm.innertube.utils.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun ArtistScreen(
    browseId: String,
    onBack: () -> Unit = {}
) {
    val colorPaletteName by rememberPreference(colorPaletteNameKey, ColorPaletteName.Dynamic)
    val colorPaletteMode by rememberPreference(colorPaletteModeKey, ColorPaletteMode.System)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val basePalette = remember(colorPaletteName, colorPaletteMode, isSystemInDarkTheme) {
        colorPaletteOf(colorPaletteName, colorPaletteMode, isSystemInDarkTheme)
    }
    val currentAppearance = LocalAppearance.current
    val baseColorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    val saveableStateHolder = rememberSaveableStateHolder()
    var tabIndex by rememberPreference(artistScreenTabIndexKey, defaultValue = 0)

    PersistMapCleanup(tagPrefix = "artist/$browseId/")

    var artist by persist<Artist?>("artist/$browseId/artist")
    var artistPage by persist<Innertube.ArtistPage?>("artist/$browseId/artistPage")

    val thumbnailUrl = artistPage?.thumbnail?.url ?: artist?.thumbnailUrl
    var artworkPalette by remember(basePalette) { mutableStateOf(basePalette) }
    var extractedColor by remember { mutableStateOf<Color?>(null) }

    LaunchedEffect(thumbnailUrl, basePalette) {
        val url = thumbnailUrl
        if (url == null) {
            artworkPalette = basePalette
            extractedColor = null
            return@LaunchedEffect
        }

        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(url.thumbnail(128))
                    .size(64)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request) as? SuccessResult
                val bitmap = (result?.drawable as? BitmapDrawable)?.bitmap
                bitmap?.let { bmp ->
                    val palette = Palette.from(bmp).generate()
                    val seedRgb = palette.getDominantColor(palette.getVibrantColor(0))
                    val atmosphericRgb = palette.getDominantColor(
                        palette.getMutedColor(palette.getVibrantColor(0))
                    )
                    val dynamicPalette = if (seedRgb != 0) {
                        dynamicColorPaletteOf(seedColor = seedRgb, isDark = basePalette.isDark)
                    } else {
                        null
                    }
                    val backdropColor = if (atmosphericRgb != 0) Color(atmosphericRgb) else null
                    dynamicPalette to backdropColor
                }
            }.getOrNull()
        }

        artworkPalette = extracted?.first ?: basePalette
        extractedColor = extracted?.second
    }

    val isolatedAppearance = remember(artworkPalette, currentAppearance.thumbnailRoundness) {
        currentAppearance.copy(colorPalette = artworkPalette)
    }

    val isolatedColorScheme = remember(artworkPalette, baseColorScheme) {
        val onAccent = if (artworkPalette.accent.luminance() > 0.5f) Color(0xFF121212) else Color.White
        baseColorScheme.copy(
            primary = artworkPalette.accent,
            onPrimary = onAccent,
            primaryContainer = artworkPalette.accent.copy(alpha = 0.22f),
            onPrimaryContainer = artworkPalette.text,
            secondary = artworkPalette.accent,
            onSecondary = onAccent,
            tertiary = artworkPalette.accent,
            onTertiary = onAccent,
            background = artworkPalette.background0,
            onBackground = artworkPalette.text,
            surface = artworkPalette.background0,
            onSurface = artworkPalette.text,
            surfaceVariant = artworkPalette.background2,
            onSurfaceVariant = artworkPalette.textSecondary,
            surfaceContainer = artworkPalette.background1,
            surfaceContainerLow = artworkPalette.background1,
            surfaceContainerHigh = artworkPalette.background2
        )
    }

    CompositionLocalProvider(LocalAppearance provides isolatedAppearance) {
        MaterialTheme(colorScheme = isolatedColorScheme) {
            val appearance = LocalAppearance.current
            val colorPalette = appearance.colorPalette
            val typography = appearance.typography

            var overviewCollapseProgress by remember { mutableFloatStateOf(0f) }
            var overviewTabsPinned by remember { mutableStateOf(false) }

            LaunchedEffect(browseId) {
                Database
                    .artist(browseId)
                    .combine(snapshotFlow { tabIndex }.map { it != 4 }) { currentArtist, mustFetch ->
                        currentArtist to mustFetch
                    }
                    .distinctUntilChanged()
                    .collect { (currentArtist, mustFetch) ->
                        artist = currentArtist

                        if (artistPage == null && (currentArtist?.timestamp == null || mustFetch)) {
                            withContext(Dispatchers.IO) {
                                Innertube.artistPage(browseId)
                                    ?.onSuccess { currentArtistPage ->
                                        artistPage = currentArtistPage

                                        Database.upsert(
                                            Artist(
                                                id = browseId,
                                                name = currentArtistPage.name,
                                                thumbnailUrl = currentArtistPage.thumbnail?.url,
                                                timestamp = System.currentTimeMillis(),
                                                bookmarkedAt = currentArtist?.bookmarkedAt
                                            )
                                        )
                                    }
                            }
                        }
                    }
            }

            val artistName = artist?.name ?: artistPage?.name ?: "Artist"

            val atmosphericColor by animateColorAsState(
                targetValue = extractedColor ?: colorPalette.background1,
                animationSpec = tween(durationMillis = 450),
                label = "artistAtmosphericColor"
            )

            val effectiveCollapseProgress by remember(tabIndex) {
                derivedStateOf {
                    if (tabIndex == 0) overviewCollapseProgress else 1f
                }
            }

            val showStickyTopTabs by remember(tabIndex) {
                derivedStateOf {
                    tabIndex != 0 || overviewTabsPinned
                }
            }

            val toggleBookmark: () -> Unit = {
                val nextBookmarkedAt = if (artist?.bookmarkedAt == null) System.currentTimeMillis() else null
                query {
                    val existing = artist
                    if (existing != null) {
                        Database.update(existing.copy(bookmarkedAt = nextBookmarkedAt))
                    } else {
                        Database.upsert(
                            Artist(
                                id = browseId,
                                name = artistName,
                                thumbnailUrl = thumbnailUrl,
                                timestamp = System.currentTimeMillis(),
                                bookmarkedAt = nextBookmarkedAt
                            )
                        )
                    }
                }
            }

            val shareArtist: () -> Unit = {
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/channel/$browseId")
                }
                context.startActivity(Intent.createChooser(sendIntent, null))
            }

            val thumbnailContent = adaptiveThumbnailContent(
                artist?.timestamp == null && artistPage == null,
                thumbnailUrl,
                CircleShape
            )

            val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
            val pinnedBarSolidColor = lerp(colorPalette.background0, atmosphericColor, 0.22f)
            val pinnedTopBarContainer = lerp(
                Color.Transparent,
                pinnedBarSolidColor.copy(alpha = 0.97f),
                effectiveCollapseProgress
            )

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = colorPalette.background0,
                topBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = pinnedTopBarContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = statusBarPadding.calculateTopPadding())
                                    .height(56.dp)
                                    .padding(horizontal = 10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Color.Black.copy(alpha = 0.44f * (1f - effectiveCollapseProgress))
                                        )
                                        .animatedClickable(onClick = onBack)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.chevron_back),
                                        contentDescription = "Back",
                                        colorFilter = ColorFilter.tint(
                                            lerp(
                                                if (colorPalette.isDark) Color.White else colorPalette.text,
                                                colorPalette.text,
                                                effectiveCollapseProgress
                                            )
                                        ),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                BasicText(
                                    text = artistName,
                                    style = typography.m.bold.color(colorPalette.text),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 6.dp)
                                        .graphicsLayer {
                                            alpha = ((effectiveCollapseProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)
                                        }
                                )

                                HeaderIconButton(
                                    icon = if (artist?.bookmarkedAt == null) {
                                        R.drawable.bookmark_outline
                                    } else {
                                        R.drawable.bookmark
                                    },
                                    color = if (artist?.bookmarkedAt != null) {
                                        colorPalette.accent
                                    } else {
                                        lerp(Color.White, colorPalette.text, effectiveCollapseProgress)
                                    },
                                    onClick = toggleBookmark
                                )

                                HeaderIconButton(
                                    icon = R.drawable.share_social,
                                    color = lerp(Color.White, colorPalette.text, effectiveCollapseProgress),
                                    onClick = shareArtist
                                )
                            }
                        }

                        if (showStickyTopTabs) {
                            Surface(
                                color = pinnedBarSolidColor.copy(alpha = 0.97f),
                                shadowElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ArtistUnderlineTabRow(
                                    selectedTabIndex = tabIndex,
                                    onTabSelected = { tabIndex = it }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colorPalette.background0)
                ) {
                    if (tabIndex != 0) {
                        Spacer(modifier = Modifier.height(innerPadding.calculateTopPadding()))
                    }

                    saveableStateHolder.SaveableStateProvider(key = tabIndex) {
                        when (tabIndex) {
                            0 -> ArtistOverview(
                                browseId = browseId,
                                artist = artist,
                                youtubeArtistPage = artistPage,
                                atmosphericColor = atmosphericColor,
                                topBarPadding = innerPadding.calculateTopPadding(),
                                selectedTabIndex = tabIndex,
                                onTabSelected = { tabIndex = it },
                                onCollapseProgressChanged = { overviewCollapseProgress = it },
                                onTabsPinnedChanged = { overviewTabsPinned = it },
                                onBookmarkClick = toggleBookmark,
                                onViewAllSongsClick = { tabIndex = 1 },
                                onViewAllAlbumsClick = { tabIndex = 2 },
                                onViewAllSinglesClick = { tabIndex = 3 },
                                onViewLibraryClick = { tabIndex = 4 },
                                onAlbumClick = { if (it.isNotBlank()) albumRoute.global(it) }
                            )

                            1 -> {
                                val binder = LocalPlayerServiceBinder.current
                                val menuState = LocalMenuState.current
                                val thumbnailSizeDp = Dimensions.thumbnails.song
                                val thumbnailSizePx = thumbnailSizeDp.px

                                ItemsPage(
                                    tag = "artist/$browseId/songs",
                                    initialPlaceholderCount = 5,
                                    continuationPlaceholderCount = 10,
                                    emptyItemsText = "This artist has no songs",
                                    itemsPageProvider = artistPage?.let { page ->
                                        ({ continuation ->
                                            withContext(Dispatchers.IO) {
                                                if (continuation == null) {
                                                    page.songsEndpoint?.takeIf { it.browseId != null }?.let { endpoint ->
                                                        Innertube.itemsPage(
                                                            browseId = endpoint.browseId.orEmpty(),
                                                            params = endpoint.params,
                                                            fromMusicResponsiveListItemRenderer = Innertube.SongItem::from
                                                        )
                                                    } ?: Result.success(
                                                        Innertube.ItemsPage(
                                                            items = page.songs,
                                                            continuation = null
                                                        )
                                                    )
                                                } else {
                                                    Innertube.itemsPageContinuation(
                                                        continuation = continuation,
                                                        fromMusicResponsiveListItemRenderer = Innertube.SongItem::from
                                                    )
                                                }
                                            }
                                        })
                                    },
                                    itemContentWithList = { song, index, songsList ->
                                        val mediaItems = remember(songsList, artistName) {
                                            songsList.map {
                                                it.asMediaItem.withPlayingFrom("artist", artistName)
                                            }
                                        }
                                        val songIndex = remember(song.key, mediaItems, index) {
                                            val idx = mediaItems.indexOfFirst { it.mediaId == song.key }
                                            if (idx != -1) idx else index.coerceIn(0, (mediaItems.size - 1).coerceAtLeast(0))
                                        }
                                        SongItem(
                                            song = song,
                                            thumbnailSizePx = thumbnailSizePx,
                                            thumbnailSizeDp = thumbnailSizeDp,
                                            modifier = Modifier.animatedCombinedClickable(
                                                onLongClick = {
                                                    menuState.display {
                                                        NonQueuedMediaItemMenu(
                                                            onDismiss = menuState::hide,
                                                            mediaItem = song.asMediaItem
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    if (mediaItems.isNotEmpty()) {
                                                        binder?.stopRadio()
                                                        binder?.player?.forcePlayAtIndex(mediaItems, songIndex)
                                                    }
                                                }
                                            )
                                        )
                                    },
                                    itemPlaceholderContent = {
                                        SongItemPlaceholder(thumbnailSizeDp = thumbnailSizeDp)
                                    }
                                )
                            }

                            2 -> {
                                val thumbnailSizeDp = Dimensions.thumbnails.album
                                val thumbnailSizePx = thumbnailSizeDp.px

                                ItemsPage(
                                    tag = "artist/$browseId/albums",
                                    initialPlaceholderCount = 4,
                                    continuationPlaceholderCount = 10,
                                    emptyItemsText = "This artist has no albums",
                                    itemsPageProvider = artistPage?.albumsEndpoint?.let { endpoint ->
                                        ({ continuation ->
                                            withContext(Dispatchers.IO) {
                                                if (continuation == null) {
                                                    Innertube.itemsPage(
                                                        browseId = endpoint.browseId.orEmpty(),
                                                        params = endpoint.params,
                                                        fromMusicTwoRowItemRenderer = Innertube.AlbumItem::from
                                                    )
                                                } else {
                                                    Innertube.itemsPageContinuation(
                                                        continuation = continuation,
                                                        fromMusicTwoRowItemRenderer = Innertube.AlbumItem::from
                                                    )
                                                }
                                            }
                                        })
                                    } ?: artistPage?.let {
                                        ({
                                            Result.success(
                                                Innertube.ItemsPage(
                                                    items = artistPage?.albums,
                                                    continuation = null
                                                )
                                            )
                                        })
                                    },
                                    itemContent = { albumItem ->
                                        AlbumItem(
                                            album = albumItem,
                                            thumbnailSizePx = thumbnailSizePx,
                                            thumbnailSizeDp = thumbnailSizeDp,
                                            modifier = Modifier
                                                .animatedClickable(onClick = {
                                                    val targetId = albumItem.info?.endpoint?.browseId.orEmpty().ifBlank { albumItem.key }
                                                    if (targetId.isNotBlank()) albumRoute.global(targetId)
                                                })
                                        )
                                    },
                                    itemPlaceholderContent = {
                                        AlbumItemPlaceholder(thumbnailSizeDp = thumbnailSizeDp)
                                    }
                                )
                            }

                            3 -> {
                                val thumbnailSizeDp = Dimensions.thumbnails.album
                                val thumbnailSizePx = thumbnailSizeDp.px

                                ItemsPage(
                                    tag = "artist/$browseId/singles",
                                    initialPlaceholderCount = 4,
                                    continuationPlaceholderCount = 10,
                                    emptyItemsText = "This artist has no singles",
                                    itemsPageProvider = artistPage?.singlesEndpoint?.let { endpoint ->
                                        ({ continuation ->
                                            withContext(Dispatchers.IO) {
                                                if (continuation == null) {
                                                    Innertube.itemsPage(
                                                        browseId = endpoint.browseId.orEmpty(),
                                                        params = endpoint.params,
                                                        fromMusicTwoRowItemRenderer = Innertube.AlbumItem::from
                                                    )
                                                } else {
                                                    Innertube.itemsPageContinuation(
                                                        continuation = continuation,
                                                        fromMusicTwoRowItemRenderer = Innertube.AlbumItem::from
                                                    )
                                                }
                                            }
                                        })
                                    } ?: artistPage?.let {
                                        ({
                                            Result.success(
                                                Innertube.ItemsPage(
                                                    items = artistPage?.singles,
                                                    continuation = null
                                                )
                                            )
                                        })
                                    },
                                    itemContent = { albumItem ->
                                        AlbumItem(
                                            album = albumItem,
                                            thumbnailSizePx = thumbnailSizePx,
                                            thumbnailSizeDp = thumbnailSizeDp,
                                            modifier = Modifier
                                                .animatedClickable(onClick = {
                                                    val targetId = albumItem.info?.endpoint?.browseId.orEmpty().ifBlank { albumItem.key }
                                                    if (targetId.isNotBlank()) albumRoute.global(targetId)
                                                })
                                        )
                                    },
                                    itemPlaceholderContent = {
                                        AlbumItemPlaceholder(thumbnailSizeDp = thumbnailSizeDp)
                                    }
                                )
                            }

                            4 -> ArtistLocalSongs(
                                browseId = browseId,
                                thumbnailContent = thumbnailContent,
                                artistName = artistName,
                                artistThumbnailUrl = thumbnailUrl
                            )
                        }
                    }
                }
            }
        }
    }
}