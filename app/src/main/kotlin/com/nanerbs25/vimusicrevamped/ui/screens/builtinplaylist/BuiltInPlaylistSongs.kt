@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.nanerbs25.vimusicrevamped.ui.screens.builtinplaylist

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.nanerbs25.vimusicrevamped.ui.components.themed.rememberMergedPadding
import it.vfsfitvnm.compose.persist.persistList
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.enums.BuiltInPlaylist
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.models.SongWithContentLength
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.InHistoryMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.NonQueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.PlaylistHeaderCard
import com.nanerbs25.vimusicrevamped.ui.components.themed.SectionHeader
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.enqueue
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.forcePlayFromBeginning
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable

@OptIn(ExperimentalMaterial3Api::class)
@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun BuiltInPlaylistSongs(
    builtInPlaylist: BuiltInPlaylist,
    onBack: () -> Unit = {},
) {
    val (colorPalette) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current

    var songs by persistList<Song>("${builtInPlaylist.name}/songs")

    LaunchedEffect(Unit) {
        when (builtInPlaylist) {
            BuiltInPlaylist.Favorites -> Database.favorites()
            BuiltInPlaylist.Offline -> Database
                .songsWithContentLength()
                .flowOn(Dispatchers.IO)
                .map { songList ->
                    songList.filter { song ->
                        song.contentLength?.let {
                            binder?.cache?.isCached(song.song.id, 0, song.contentLength)
                        } ?: false
                    }.map(SongWithContentLength::song)
                }
            BuiltInPlaylist.History -> Database.history()
        }.collect { songs = it }
    }

    val thumbnailSizeDp = Dimensions.thumbnails.song
    val thumbnailSizePx = thumbnailSizeDp.px

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val lazyListState = rememberLazyListState()

    val playlistTitle = when (builtInPlaylist) {
        BuiltInPlaylist.Favorites -> "Favorites"
        BuiltInPlaylist.Offline -> "Offline"
        BuiltInPlaylist.History -> "History"
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorPalette.background0,
        topBar = {
            Header(
                title = playlistTitle,
                scrollBehavior = scrollBehavior,
                leadingContent = {
                    HeaderIconButton(
                        icon = R.drawable.chevron_back,
                        color = colorPalette.text,
                        onClick = onBack
                    )
                }
            )
        }
    ) { innerPadding ->
        val mergedPadding = rememberMergedPadding(innerPadding)

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = lazyListState,
                contentPadding = mergedPadding,
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "builtin-playlist-header-card") {
                    PlaylistHeaderCard(
                        title = playlistTitle,
                        subtitle = "${songs.size} tracks",
                        thumbnailUrl = songs.firstOrNull()?.thumbnailUrl,
                        onPlayClick = {
                            val (sourceType, sourceName) = when (builtInPlaylist) {
                                BuiltInPlaylist.Favorites -> "favorited songs" to "Favorites"
                                BuiltInPlaylist.Offline -> "offline" to "Offline"
                                BuiltInPlaylist.History -> "history" to "History"
                            }
                            val mediaItems = songs.map(Song::asMediaItem).withPlayingFrom(sourceType, sourceName)
                            if (mediaItems.isNotEmpty()) {
                                binder?.stopRadio()
                                binder?.player?.forcePlayFromBeginning(mediaItems)
                            }
                        },
                        onShuffleClick = {
                            val (sourceType, sourceName) = when (builtInPlaylist) {
                                BuiltInPlaylist.Favorites -> "favorited songs" to "Favorites"
                                BuiltInPlaylist.Offline -> "offline" to "Offline"
                                BuiltInPlaylist.History -> "history" to "History"
                            }
                            val mediaItems = songs.map(Song::asMediaItem).withPlayingFrom(sourceType, sourceName)
                            if (mediaItems.isNotEmpty()) {
                                binder?.stopRadio()
                                binder?.player?.forcePlayFromBeginning(mediaItems.shuffled())
                            }
                        },
                        secondaryIconId = R.drawable.enqueue,
                        onSecondaryClick = {
                            binder?.player?.enqueue(songs.map(Song::asMediaItem))
                        }
                    )
                }

                item(key = "built-in-tracks-heading") {
                    SectionHeader(
                        title = "Tracks",
                        subtitle = "${songs.size} tracks"
                    )
                }

                itemsIndexed(
                    items = songs,
                    key = { index, song -> "${song.id}_$index" }
                ) { index, song ->
                    val mediaItem = song.asMediaItem
                    SongItem(
                        song = song,
                        thumbnailSizeDp = thumbnailSizeDp,
                        thumbnailSizePx = thumbnailSizePx,
                        modifier = Modifier
                            .animatedCombinedClickable(
                                onLongClick = {
                                    menuState.display {
                                        when (builtInPlaylist) {
                                            BuiltInPlaylist.Favorites, BuiltInPlaylist.Offline -> NonQueuedMediaItemMenu(
                                                onDismiss = menuState::hide,
                                                mediaItem = mediaItem,
                                            )
                                            BuiltInPlaylist.History -> InHistoryMediaItemMenu(
                                                onDismiss = menuState::hide,
                                                song = song,
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    val (sourceType, sourceName) = when (builtInPlaylist) {
                                        BuiltInPlaylist.Favorites -> "favorited songs" to "Favorites"
                                        BuiltInPlaylist.Offline -> "offline" to "Offline"
                                        BuiltInPlaylist.History -> "history" to "History"
                                    }
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayAtIndex(
                                        songs.map(Song::asMediaItem).withPlayingFrom(sourceType, sourceName),
                                        index
                                    )
                                }
                            )
                    )
                }
            }

            FloatingActionsContainerWithScrollToTop(
                lazyListState = lazyListState,
                iconId = R.drawable.shuffle,
                onClick = {
                    val mediaItems = songs.map(Song::asMediaItem)
                    if (mediaItems.isNotEmpty()) {
                        binder?.stopRadio()
                        binder?.player?.forcePlayFromBeginning(mediaItems.shuffled())
                    }
                }
            )
        }
    }
}
