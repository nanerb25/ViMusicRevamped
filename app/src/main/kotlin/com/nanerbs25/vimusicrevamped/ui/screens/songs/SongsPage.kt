package com.nanerbs25.vimusicrevamped.ui.screens.songs

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.enums.SongSortBy
import com.nanerbs25.vimusicrevamped.enums.SortOrder
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.InHistoryMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import com.nanerbs25.vimusicrevamped.utils.songSortByKey
import com.nanerbs25.vimusicrevamped.utils.songSortOrderKey
import androidx.compose.animation.ExperimentalAnimationApi
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun SongsPage(
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val windowInsets = LocalPlayerAwareWindowInsets.current

    var sortBy by rememberPreference(songSortByKey, SongSortBy.DateAdded)
    var sortOrder by rememberPreference(songSortOrderKey, SortOrder.Descending)

    val songsFlow = remember(sortBy, sortOrder) {
        when (sortBy) {
            SongSortBy.PlayTime -> if (sortOrder == SortOrder.Ascending) Database.songsByPlayTimeAsc() else Database.songsByPlayTimeDesc()
            SongSortBy.Title -> if (sortOrder == SortOrder.Ascending) Database.songsByTitleAsc() else Database.songsByTitleDesc()
            SongSortBy.DateAdded -> if (sortOrder == SortOrder.Ascending) Database.songsByRowIdAsc() else Database.songsByRowIdDesc()
        }
    }

    val songs by songsFlow.collectAsState(initial = emptyList())
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val songThumbnailSizeDp = Dimensions.thumbnails.song
    val songThumbnailSizePx = songThumbnailSizeDp.px

    Scaffold(
        topBar = {
            Header(
                title = "Songs",
                scrollBehavior = scrollBehavior,
                actionsContent = {
                    HeaderIconButton(
                        icon = R.drawable.search,
                        color = com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance.current.colorPalette.text,
                        onClick = onSearchClick
                    )
                }
            )
        },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                FilterChip(
                    selected = sortBy == SongSortBy.DateAdded,
                    onClick = {
                        if (sortBy == SongSortBy.DateAdded) {
                            sortOrder = if (sortOrder == SortOrder.Ascending) SortOrder.Descending else SortOrder.Ascending
                        } else {
                            sortBy = SongSortBy.DateAdded
                        }
                    },
                    label = { Text("Date Added") }
                )

                FilterChip(
                    selected = sortBy == SongSortBy.Title,
                    onClick = {
                        if (sortBy == SongSortBy.Title) {
                            sortOrder = if (sortOrder == SortOrder.Ascending) SortOrder.Descending else SortOrder.Ascending
                        } else {
                            sortBy = SongSortBy.Title
                        }
                    },
                    label = { Text("Title") }
                )

                FilterChip(
                    selected = sortBy == SongSortBy.PlayTime,
                    onClick = {
                        if (sortBy == SongSortBy.PlayTime) {
                            sortOrder = if (sortOrder == SortOrder.Ascending) SortOrder.Descending else SortOrder.Ascending
                        } else {
                            sortBy = SongSortBy.PlayTime
                        }
                    },
                    label = { Text("Play Time") }
                )
            }

            if (songs.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Button(
                        onClick = {
                            val mediaItems = songs.map(Song::asMediaItem).withPlayingFrom("songs", null)
                            binder?.stopRadio()
                            binder?.player?.forcePlayAtIndex(mediaItems, 0)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.play),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play All")
                    }

                    FilledTonalButton(
                        onClick = {
                            val mediaItems = songs.map(Song::asMediaItem).shuffled().withPlayingFrom("songs", null)
                            binder?.stopRadio()
                            binder?.player?.forcePlayAtIndex(mediaItems, 0)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.shuffle),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Shuffle")
                    }
                }
            }

            LazyColumn(
                contentPadding = windowInsets.only(WindowInsetsSides.Bottom).asPaddingValues(),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = songs,
                    key = { _, song -> song.id },
                    contentType = { _, _ -> "song" }
                ) { index, song ->
                    SongItem(
                        song = song,
                        thumbnailSizePx = songThumbnailSizePx,
                        thumbnailSizeDp = songThumbnailSizeDp,
                        modifier = Modifier
                            .animatedCombinedClickable(
                                onLongClick = {
                                    menuState.display {
                                        InHistoryMediaItemMenu(
                                            onDismiss = menuState::hide,
                                            song = song
                                        )
                                    }
                                },
                                onClick = {
                                    val mediaItems = songs.map(Song::asMediaItem).withPlayingFrom("songs", null)
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayAtIndex(mediaItems, index)
                                }
                            )
                    )
                }
            }
        }
    }
}
