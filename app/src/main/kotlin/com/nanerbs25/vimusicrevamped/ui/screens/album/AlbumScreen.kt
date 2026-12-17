package com.nanerbs25.vimusicrevamped.ui.screens.album

import android.content.Intent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.nanerbs25.vimusicrevamped.models.Album
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.models.SongAlbumMap
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.themed.Scaffold
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.screens.albumRoute
import com.nanerbs25.vimusicrevamped.ui.styling.ColorPalette
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.colorPaletteOf
import com.nanerbs25.vimusicrevamped.ui.styling.dynamicColorPaletteOf
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.colorPaletteModeKey
import com.nanerbs25.vimusicrevamped.utils.colorPaletteNameKey
import com.nanerbs25.vimusicrevamped.utils.enqueue
import com.nanerbs25.vimusicrevamped.utils.forcePlayFromBeginning
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import com.nanerbs25.vimusicrevamped.utils.toast
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import it.vfsfitvnm.compose.persist.PersistMapCleanup
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.compose.persist.persistList
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.requests.albumPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun AlbumScreen(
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

    var album by persist<Album?>("album/$browseId/album")
    var albumPage by persist<Innertube.PlaylistOrAlbumPage?>("album/$browseId/albumPage")
    var songs by persistList<Song>("album/$browseId/songs")

    var artworkPalette by remember(basePalette) { mutableStateOf<ColorPalette>(basePalette) }
    val context = LocalContext.current
    val thumbnailUrl = album?.thumbnailUrl ?: albumPage?.thumbnail?.url

    LaunchedEffect(thumbnailUrl, basePalette) {
        val url = thumbnailUrl
        if (url == null) {
            artworkPalette = basePalette
            return@LaunchedEffect
        }
        val palette = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(url.thumbnail(128))
                    .size(64)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request) as? SuccessResult
                val bitmap = (result?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                bitmap?.let { bmp ->
                    val p = Palette.from(bmp).generate()
                    val rgb = p.getDominantColor(p.getVibrantColor(0))
                    if (rgb != 0) dynamicColorPaletteOf(seedColor = rgb, isDark = basePalette.isDark) else null
                }
            }.getOrNull()
        }
        if (palette != null) {
            artworkPalette = palette
        } else {
            artworkPalette = basePalette
        }
    }

    val isolatedAppearance = remember(artworkPalette, currentAppearance.thumbnailRoundness) {
        currentAppearance.copy(colorPalette = artworkPalette)
    }

    CompositionLocalProvider(LocalAppearance provides isolatedAppearance) {
        PersistMapCleanup(tagPrefix = "album/$browseId/")

        LaunchedEffect(browseId) {
            Database.albumSongs(browseId).collect { songs = it }
        }

        LaunchedEffect(browseId) {
            Database.album(browseId).collect { currentAlbum ->
                album = currentAlbum
            }
        }

        LaunchedEffect(browseId) {
            withContext(Dispatchers.IO) {
                Innertube.albumPage(BrowseBody(browseId = browseId))
                    ?.onSuccess { currentAlbumPage ->
                        albumPage = currentAlbumPage

                        query {
                            Database.clearAlbum(browseId)

                            Database.upsert(
                                Album(
                                    id = browseId,
                                    title = currentAlbumPage.title,
                                    thumbnailUrl = currentAlbumPage.thumbnail?.url,
                                    year = currentAlbumPage.year,
                                    authorsText = currentAlbumPage.authors
                                        ?.mapNotNull { it.name?.takeIf(String::isNotBlank) }
                                        ?.joinToString(" • "),
                                    shareUrl = currentAlbumPage.url,
                                    timestamp = System.currentTimeMillis(),
                                    bookmarkedAt = album?.bookmarkedAt
                                ),
                                currentAlbumPage
                                    .songsPage
                                    ?.items
                                    ?.map(Innertube.SongItem::asMediaItem)
                                    ?.onEach(Database::insert)
                                    ?.mapIndexed { position, mediaItem ->
                                        SongAlbumMap(
                                            songId = mediaItem.mediaId,
                                            albumId = browseId,
                                            position = position
                                        )
                                    } ?: emptyList()
                            )
                        }
                    }
            }
        }

        val (colorPalette, typography) = LocalAppearance.current
        val binder = LocalPlayerServiceBinder.current
        val menuState = LocalMenuState.current
        val context = LocalContext.current

        val openAlbumOptionsMenu: () -> Unit = {
            menuState.display {
                val isBookmarked = album?.bookmarkedAt != null

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(colorPalette.background1)
                        .padding(vertical = 12.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        BasicText(
                            text = album?.title.orEmpty().ifBlank { "Album" },
                            style = typography.m.bold.color(colorPalette.text),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        album?.authorsText?.takeIf { it.isNotBlank() }?.let { authors ->
                            BasicText(
                                text = authors,
                                style = typography.xs.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colorPalette.background2)
                    )

                    AlbumOverflowMenuRow(
                        iconId = if (isBookmarked) R.drawable.bookmark else R.drawable.bookmark_outline,
                        label = if (isBookmarked) "Remove from library" else "Save to library",
                        tint = if (isBookmarked) colorPalette.accent else colorPalette.text,
                        onClick = {
                            menuState.hide()
                            val bookmarkedAt = if (isBookmarked) null else System.currentTimeMillis()
                            query {
                                album
                                    ?.copy(bookmarkedAt = bookmarkedAt)
                                    ?.let(Database::update)
                            }
                        }
                    )

                    AlbumOverflowMenuRow(
                        iconId = R.drawable.shuffle,
                        label = "Shuffle play",
                        tint = colorPalette.text,
                        onClick = {
                            menuState.hide()
                            val mediaItems = songs.map(Song::asMediaItem).withPlayingFrom("album", album?.title)
                            if (mediaItems.isNotEmpty()) {
                                binder?.stopRadio()
                                binder?.player?.forcePlayFromBeginning(mediaItems.shuffled())
                            }
                        }
                    )

                    AlbumOverflowMenuRow(
                        iconId = R.drawable.enqueue,
                        label = "Add album to queue",
                        tint = colorPalette.text,
                        onClick = {
                            menuState.hide()
                            val mediaItems = songs.map(Song::asMediaItem).withPlayingFrom("album", album?.title)
                            if (mediaItems.isNotEmpty()) {
                                binder?.stopRadio()
                                binder?.player?.enqueue(mediaItems)
                                context.toast("Added album to queue")
                            }
                        }
                    )

                    AlbumOverflowMenuRow(
                        iconId = R.drawable.share_social,
                        label = "Share",
                        tint = colorPalette.text,
                        onClick = {
                            menuState.hide()
                            album?.shareUrl?.let { url ->
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, url)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, null))
                            }
                        }
                    )
                }
            }
        }

        Scaffold(
            topIconButtonId = R.drawable.chevron_back,
            onTopIconButtonClick = onBack,
            tabIndex = 0,
            onTabChanged = {},
            tabColumnContent = {}
        ) {
            AlbumSongs(
                browseId = browseId,
                album = album,
                otherVersions = albumPage?.otherVersions.orEmpty(),
                onBack = onBack,
                onMenuClick = openAlbumOptionsMenu,
                onAlbumClick = { targetId ->
                    if (targetId.isNotBlank()) albumRoute.global(targetId)
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun AlbumOverflowMenuRow(
    iconId: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    val (_, typography) = LocalAppearance.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animatedClickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Icon(
            painter = painterResource(iconId),
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        BasicText(
            text = label,
            style = typography.s.semiBold.color(tint),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
