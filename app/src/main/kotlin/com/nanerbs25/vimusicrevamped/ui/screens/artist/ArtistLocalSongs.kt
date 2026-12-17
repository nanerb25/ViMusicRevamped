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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.MusicBars
import com.nanerbs25.vimusicrevamped.ui.components.ShimmerHost
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.NonQueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable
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
import com.nanerbs25.vimusicrevamped.utils.enqueue
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.forcePlayFromBeginning
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import com.nanerbs25.vimusicrevamped.utils.toast
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import it.vfsfitvnm.compose.persist.persist

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun ArtistLocalSongs(
    browseId: String,
    @Suppress("UNUSED_PARAMETER") thumbnailContent: @Composable () -> Unit,
    artistName: String = "Artist",
    artistThumbnailUrl: String? = null,
    @Suppress("UNUSED_PARAMETER") headerContent: @Composable (textButton: (@Composable () -> Unit)?) -> Unit = {},
) {
    val binder = LocalPlayerServiceBinder.current
    val (colorPalette, typography) = LocalAppearance.current
    val thumbnailShape = LocalAppearance.current.thumbnailShape
    val menuState = LocalMenuState.current
    val context = LocalContext.current

    var songs by persist<List<Song>?>("artist/$browseId/localSongs")

    LaunchedEffect(browseId) {
        Database.artistSongs(browseId).collect { songs = it }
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
    val lazyListState = rememberLazyListState()

    val musicBarsTransition = updateTransition(
        targetState = currentMediaId,
        label = "artistLocalSongsPlayingBars"
    )

    val bottomInset = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomInset + 84.dp
            ),
            modifier = Modifier
                .background(colorPalette.background0)
                .fillMaxSize()
        ) {
            item(key = "library-header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Box(modifier = Modifier.size(54.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(colorPalette.background2)
                        ) {
                            if (artistThumbnailUrl != null) {
                                AsyncImage(
                                    model = artistThumbnailUrl,
                                    contentDescription = artistName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.person),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colorPalette.textDisabled),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(colorPalette.accent)
                                .border(1.5.dp, colorPalette.background0, CircleShape)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.heart),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colorPalette.onAccent),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BasicText(
                            text = "Liked songs",
                            style = typography.m.bold.color(colorPalette.text),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            text = when (val count = songs?.size ?: 0) {
                                0 -> "No saved songs"
                                1 -> "1 song • $artistName"
                                else -> "$count songs • $artistName"
                            },
                            style = typography.xs.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .border(
                                1.dp,
                                colorPalette.textSecondary.copy(alpha = 0.45f),
                                CircleShape
                            )
                            .animatedClickable {
                                val currentSongs = songs.orEmpty()
                                if (currentSongs.isNotEmpty()) {
                                    val items = currentSongs.map {
                                        it.asMediaItem.withPlayingFrom("artist", artistName)
                                    }
                                    binder?.player?.enqueue(items)
                                    context.toast("Added ${items.size} songs to queue")
                                }
                            }
                            .padding(horizontal = 14.dp)
                    ) {
                        BasicText(
                            text = "Enqueue",
                            style = typography.xs.semiBold.color(colorPalette.text)
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(colorPalette.accent)
                            .animatedClickable {
                                val currentSongs = songs.orEmpty()
                                if (currentSongs.isNotEmpty()) {
                                    val items = currentSongs.map {
                                        it.asMediaItem.withPlayingFrom("artist", artistName)
                                    }
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayFromBeginning(items)
                                }
                            }
                    ) {
                        Image(
                            painter = painterResource(R.drawable.play),
                            contentDescription = "Play saved songs",
                            colorFilter = ColorFilter.tint(colorPalette.onAccent),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            when {
                songs == null -> {
                    item(key = "loading") {
                        ShimmerHost {
                            repeat(4) {
                                SongItemPlaceholder(thumbnailSizeDp = songThumbnailSizeDp)
                            }
                        }
                    }
                }

                songs.isNullOrEmpty() -> {
                    item(key = "empty-library") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(colorPalette.background2)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.musical_notes),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            BasicText(
                                text = "No liked songs yet",
                                style = typography.s.bold.color(colorPalette.text).copy(
                                    textAlign = TextAlign.Center
                                )
                            )

                            BasicText(
                                text = "Songs by $artistName that you play or like will appear here.",
                                style = typography.xs.secondary.copy(textAlign = TextAlign.Center)
                            )
                        }
                    }
                }

                else -> {
                    val loadedSongs = songs.orEmpty()
                    itemsIndexed(
                        items = loadedSongs,
                        key = { index, song -> "${song.id}_$index" }
                    ) { index, song ->
                        val isPlayingThisSong = currentMediaId == song.id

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
                                            binder?.stopRadio()
                                            binder?.player?.forcePlayAtIndex(
                                                loadedSongs.map {
                                                    it.asMediaItem.withPlayingFrom("artist", artistName)
                                                },
                                                index
                                            )
                                        }
                                    }
                                )
                                .padding(horizontal = 6.dp)
                        ) {
                            SongItem(
                                song = song,
                                thumbnailSizeDp = songThumbnailSizeDp,
                                thumbnailSizePx = songThumbnailSizePx,
                                onThumbnailContent = {
                                    musicBarsTransition.AnimatedVisibility(
                                        visible = { it == song.id },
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
                }
            }
        }

        if (!songs.isNullOrEmpty()) {
            FloatingActionsContainerWithScrollToTop(
                lazyListState = lazyListState,
                iconId = R.drawable.shuffle,
                onClick = {
                    val currentSongs = songs.orEmpty()
                    if (currentSongs.isNotEmpty()) {
                        binder?.stopRadio()
                        binder?.player?.forcePlayFromBeginning(
                            currentSongs.shuffled().map {
                                it.asMediaItem.withPlayingFrom("artist", artistName)
                            }
                        )
                    }
                }
            )
        }
    }
}