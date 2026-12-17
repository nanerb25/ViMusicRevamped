package com.nanerbs25.vimusicrevamped.ui.screens.playlist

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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.nanerbs25.vimusicrevamped.models.Playlist
import com.nanerbs25.vimusicrevamped.models.SongPlaylistMap
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.transaction
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.themed.Scaffold
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextFieldDialog
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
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
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.playlistPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun PlaylistScreen(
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

    var playlistPage by persist<Innertube.PlaylistOrAlbumPage?>("playlist/$browseId/playlistPage")
    var artworkPalette by remember(basePalette) { mutableStateOf<ColorPalette>(basePalette) }
    val context = LocalContext.current
    val thumbnailUrl = playlistPage?.thumbnail?.url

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
        val (colorPalette, typography) = LocalAppearance.current
        val binder = LocalPlayerServiceBinder.current
        val menuState = LocalMenuState.current

        var isImportingPlaylist by rememberSaveable { mutableStateOf(false) }
        var isSavedToLibrary by rememberSaveable(browseId) { mutableStateOf(false) }

        PersistMapCleanup(tagPrefix = "playlist/$browseId")

        LaunchedEffect(browseId) {
            if (playlistPage == null) {
                playlistPage = withContext(Dispatchers.IO) {
                    Innertube.playlistPage(browseId = browseId)?.getOrNull()
                }
            }
        }

        val isAlbum = remember(browseId, playlistPage?.authors) {
            playlistPage.isAlbumPage(browseId)
        }
        val songs = playlistPage?.songsPage?.items.orEmpty()
        val shareUrl = remember(playlistPage?.url, browseId, isAlbum) {
            playlistPage?.url?.takeIf { it.isNotBlank() }
                ?: if (isAlbum) {
                    "https://music.youtube.com/browse/$browseId"
                } else {
                    "https://music.youtube.com/playlist?list=${browseId.removePrefix("VL")}"
                }
        }

        if (isImportingPlaylist) {
            TextFieldDialog(
                hintText = "Enter the playlist name",
                initialTextInput = playlistPage?.title ?: "",
                onDismiss = { isImportingPlaylist = false },
                onDone = { text ->
                    isSavedToLibrary = true
                    query {
                        transaction {
                            val playlistId = Database.insert(Playlist(name = text, browseId = browseId))

                            playlistPage?.songsPage?.items
                                ?.map(Innertube.SongItem::asMediaItem)
                                ?.onEach(Database::insert)
                                ?.mapIndexed { index, mediaItem ->
                                    SongPlaylistMap(
                                        songId = mediaItem.mediaId,
                                        playlistId = playlistId,
                                        position = index
                                    )
                                }?.let(Database::insertSongPlaylistMaps)
                        }
                    }
                    context.toast("Saved playlist to library")
                }
            )
        }

        val openPlaylistOptionsMenu: () -> Unit = {
            menuState.display {
                val authorsText = playlistPage?.resolvedAuthorsText(isAlbum)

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
                            text = playlistPage?.title.orEmpty().ifBlank { if (isAlbum) "Album" else "Playlist" },
                            style = typography.m.bold.color(colorPalette.text),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!authorsText.isNullOrBlank()) {
                            BasicText(
                                text = authorsText,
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

                    PlaylistOverflowMenuRow(
                        iconId = if (isSavedToLibrary) R.drawable.checkmark else R.drawable.add,
                        label = if (isSavedToLibrary) "Saved to library" else "Save to library",
                        tint = if (isSavedToLibrary) colorPalette.accent else colorPalette.text,
                        onClick = {
                            menuState.hide()
                            isImportingPlaylist = true
                        }
                    )

                    PlaylistOverflowMenuRow(
                        iconId = R.drawable.shuffle,
                        label = "Shuffle play",
                        tint = colorPalette.text,
                        onClick = {
                            menuState.hide()
                            val mediaItems = songs
                                .map(Innertube.SongItem::asMediaItem)
                                .withPlayingFrom(if (isAlbum) "album" else "playlist", playlistPage?.title)
                            if (mediaItems.isNotEmpty()) {
                                binder?.stopRadio()
                                binder?.player?.forcePlayFromBeginning(mediaItems.shuffled())
                            }
                        }
                    )

                    PlaylistOverflowMenuRow(
                        iconId = R.drawable.enqueue,
                        label = if (isAlbum) "Add album to queue" else "Add playlist to queue",
                        tint = colorPalette.text,
                        onClick = {
                            menuState.hide()
                            val mediaItems = songs
                                .map(Innertube.SongItem::asMediaItem)
                                .withPlayingFrom(if (isAlbum) "album" else "playlist", playlistPage?.title)
                            if (mediaItems.isNotEmpty()) {
                                binder?.stopRadio()
                                binder?.player?.enqueue(mediaItems)
                                context.toast(if (isAlbum) "Added album to queue" else "Added playlist to queue")
                            }
                        }
                    )

                    PlaylistOverflowMenuRow(
                        iconId = R.drawable.share_social,
                        label = "Share",
                        tint = colorPalette.text,
                        onClick = {
                            menuState.hide()
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareUrl)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, null))
                        }
                    )
                }
            }
        }

        Scaffold(
            topIconButtonId = R.drawable.chevron_back,
            onTopIconButtonClick = onBack,
            tabIndex = 0,
            onTabChanged = { },
            tabColumnContent = { Item ->
                Item(0, "Songs", R.drawable.musical_notes)
            }
        ) { currentTabIndex ->
            when (currentTabIndex) {
                0 -> PlaylistSongList(
                    browseId = browseId,
                    playlistPage = playlistPage,
                    isSavedToLibrary = isSavedToLibrary,
                    onSaveClick = { isImportingPlaylist = true },
                    onBack = onBack,
                    onMenuClick = openPlaylistOptionsMenu,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun PlaylistOverflowMenuRow(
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
