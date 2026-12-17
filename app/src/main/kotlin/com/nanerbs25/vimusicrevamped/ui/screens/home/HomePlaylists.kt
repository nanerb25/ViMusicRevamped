@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.nanerbs25.vimusicrevamped.ui.screens.home

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.nanerbs25.vimusicrevamped.ui.components.themed.rememberMergedPadding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.vfsfitvnm.compose.persist.persistList
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.enums.AlbumSortBy
import com.nanerbs25.vimusicrevamped.enums.ArtistSortBy
import com.nanerbs25.vimusicrevamped.enums.BuiltInPlaylist
import com.nanerbs25.vimusicrevamped.enums.PlaylistSortBy
import com.nanerbs25.vimusicrevamped.enums.SortOrder
import com.nanerbs25.vimusicrevamped.models.Playlist
import com.nanerbs25.vimusicrevamped.models.PlaylistPreview
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.SecondaryTextButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.SectionHeader
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextFieldDialog
import com.nanerbs25.vimusicrevamped.ui.items.PlaylistItem
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.align
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.playlistSortByKey
import com.nanerbs25.vimusicrevamped.utils.playlistSortOrderKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable

@OptIn(ExperimentalMaterial3Api::class)
@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Composable
fun HomePlaylists(
    onBuiltInPlaylist: (BuiltInPlaylist) -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onAlbumsClick: () -> Unit,
    onArtistsClick: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSearchClick: () -> Unit = {},
) {
    val (colorPalette, typography) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current

    var isCreatingANewPlaylist by rememberSaveable { mutableStateOf(false) }

    if (isCreatingANewPlaylist) {
        TextFieldDialog(
            hintText = "Enter the playlist name",
            onDismiss = { isCreatingANewPlaylist = false },
            onDone = { text ->
                query {
                    Database.insert(Playlist(name = text))
                }
            }
        )
    }

    var sortBy by rememberPreference(playlistSortByKey, PlaylistSortBy.DateAdded)
    var sortOrder by rememberPreference(playlistSortOrderKey, SortOrder.Descending)

    var items by persistList<PlaylistPreview>("home/playlists")
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var favoritesCount by remember { mutableIntStateOf(0) }
    var offlineCount by remember { mutableIntStateOf(0) }
    var historyCount by remember { mutableIntStateOf(0) }
    var albumsCount by remember { mutableIntStateOf(0) }
    var artistsCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        Database.favorites().collect { favoritesCount = it.size }
    }
    LaunchedEffect(binder) {
        Database.songsWithContentLength().collect { songList ->
            offlineCount = songList.count { song ->
                song.contentLength?.let {
                    binder?.cache?.isCached(song.song.id, 0, it)
                } ?: false
            }
        }
    }
    LaunchedEffect(Unit) {
        Database.history(1000).collect { historyCount = it.size }
    }
    LaunchedEffect(Unit) {
        Database.albums(AlbumSortBy.DateAdded, SortOrder.Descending).collect { albumsCount = it.size }
    }
    LaunchedEffect(Unit) {
        Database.artists(ArtistSortBy.DateAdded, SortOrder.Descending).collect { artistsCount = it.size }
    }

    val filteredItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items
        else items.filter { playlistPreview ->
            playlistPreview.playlist.name.contains(searchQuery, ignoreCase = true)
        }
    }

    LaunchedEffect(sortBy, sortOrder) {
        Database.playlistPreviews(sortBy, sortOrder).collect { items = it }
    }

    val sortOrderIconRotation by animateFloatAsState(
        targetValue = if (sortOrder == SortOrder.Ascending) 0f else 180f,
        animationSpec = tween(durationMillis = 400, easing = LinearEasing)
    )

    val thumbnailSizeDp = 108.dp
    val thumbnailSizePx = thumbnailSizeDp.px

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val lazyGridState = rememberLazyGridState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorPalette.background0,
        topBar = {
            if (isSearching) {
                Header(
                    scrollBehavior = scrollBehavior,
                    titleContent = {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            textStyle = typography.l.medium.align(TextAlign.Start).color(colorPalette.text),
                            singleLine = true,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                ) {
                    if (searchQuery.isNotEmpty()) {
                        SecondaryTextButton(
                            text = "Clear",
                            onClick = { searchQuery = "" }
                        )
                    }
                    HeaderIconButton(
                        icon = R.drawable.close,
                        color = colorPalette.text,
                        onClick = {
                            isSearching = false
                            searchQuery = ""
                        }
                    )
                }
            } else {
                Header(
                    title = "Library",
                    scrollBehavior = scrollBehavior
                ) {
                    HeaderIconButton(
                        icon = R.drawable.search,
                        color = colorPalette.text,
                        onClick = { isSearching = true }
                    )
                }
            }
        }
    ) { innerPadding ->
        val mergedPadding = rememberMergedPadding(innerPadding)

        Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                state = lazyGridState,
                columns = GridCells.Fixed(2),
                contentPadding = mergedPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorPalette.background0)
                    .padding(horizontal = 16.dp)
            ) {
                if (!isSearching) {
                    item(key = "library-collections", span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader(
                            title = "Your collection",
                            subtitle = "Favorites, downloaded, history, albums and artists",
                            horizontalPadding = false,
                            isHasStartSpacing = false
                        )
                    }

                    item(key = "favorites") {
                        CollectionCard(
                            icon = R.drawable.heart,
                            title = "Favorites",
                            count = favoritesCount,
                            onClick = { onBuiltInPlaylist(BuiltInPlaylist.Favorites) }
                        )
                    }

                    item(key = "offline") {
                        CollectionCard(
                            icon = R.drawable.download,
                            title = "Downloaded",
                            count = offlineCount,
                            onClick = { onBuiltInPlaylist(BuiltInPlaylist.Offline) }
                        )
                    }

                    item(key = "history") {
                        CollectionCard(
                            icon = R.drawable.time,
                            title = "History",
                            count = historyCount,
                            onClick = { onBuiltInPlaylist(BuiltInPlaylist.History) }
                        )
                    }

                    item(key = "library-albums") {
                        CollectionCard(
                            icon = R.drawable.disc,
                            title = "Albums",
                            count = albumsCount,
                            onClick = onAlbumsClick
                        )
                    }

                    item(key = "library-artists") {
                        CollectionCard(
                            icon = R.drawable.person,
                            title = "Artists",
                            count = artistsCount,
                            onClick = onArtistsClick
                        )
                    }
                }

                item(key = "playlists-section", span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SectionHeader(
                            title = if (isSearching) "Search results" else "Playlists",
                            subtitle = if (filteredItems.isEmpty()) "No playlists found" else "${filteredItems.size} playlists",
                            horizontalPadding = false,
                            isHasStartSpacing = false,
                            modifier = Modifier.weight(1f)
                        )

                        if (!isSearching) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                HeaderIconButton(
                                    icon = R.drawable.medical,
                                    color = if (sortBy == PlaylistSortBy.SongCount) colorPalette.text else colorPalette.textDisabled,
                                    onClick = { sortBy = PlaylistSortBy.SongCount }
                                )

                                HeaderIconButton(
                                    icon = R.drawable.text,
                                    color = if (sortBy == PlaylistSortBy.Name) colorPalette.text else colorPalette.textDisabled,
                                    onClick = { sortBy = PlaylistSortBy.Name }
                                )

                                HeaderIconButton(
                                    icon = R.drawable.time,
                                    color = if (sortBy == PlaylistSortBy.DateAdded) colorPalette.text else colorPalette.textDisabled,
                                    onClick = { sortBy = PlaylistSortBy.DateAdded }
                                )

                                HeaderIconButton(
                                    icon = R.drawable.arrow_up,
                                    color = colorPalette.text,
                                    onClick = { sortOrder = !sortOrder },
                                    modifier = Modifier.graphicsLayer { rotationZ = sortOrderIconRotation }
                                )
                            }
                        }
                    }
                }

                if (filteredItems.isEmpty()) {
                    item(key = "empty-playlists", span = { GridItemSpan(maxLineSpan) }) {
                        BasicText(
                            text = if (isSearching) "No matching playlists found." else "No custom playlists yet. Create one to get started.",
                            style = typography.xs.secondary.center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 24.dp)
                        )
                    }
                }

                items(items = filteredItems.distinctBy { it.playlist.id }, key = { it.playlist.id }) { playlistPreview ->
                    PlaylistItem(
                        playlist = playlistPreview,
                        thumbnailSizeDp = thumbnailSizeDp,
                        thumbnailSizePx = thumbnailSizePx,
                        alternative = true,
                        modifier = Modifier
                            .animatedClickable(onClick = { onPlaylistClick(playlistPreview.playlist) })
                            .animateItem()
                    )
                }
            }

            FloatingActionsContainerWithScrollToTop(
                lazyGridState = lazyGridState,
                alwaysVisibleIconId = R.drawable.add,
                onAlwaysVisibleClick = { isCreatingANewPlaylist = true }
            )
        }
    }
}

@Composable
private fun CollectionCard(
    icon: Int,
    title: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        onClick = onClick,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(100.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )

                Text(
                    text = "$count",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
