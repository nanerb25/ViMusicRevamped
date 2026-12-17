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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.nanerbs25.vimusicrevamped.ui.components.themed.rememberMergedPadding
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.vfsfitvnm.compose.persist.persistList
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.enums.SongSortBy
import com.nanerbs25.vimusicrevamped.enums.SortOrder
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.InHistoryMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.SecondaryTextButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.SectionHeader
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.onOverlay
import com.nanerbs25.vimusicrevamped.ui.styling.overlay
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.align
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.songSortByKey
import com.nanerbs25.vimusicrevamped.utils.songSortOrderKey
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun HomeSongs(
    @Suppress("UNUSED_PARAMETER") onSearchClick: () -> Unit = {},
    onSelectLocalMusic: () -> Unit
) {
    val (colorPalette, typography) = LocalAppearance.current
    val thumbnailShape = LocalAppearance.current.thumbnailShape
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current

    val thumbnailSizeDp = Dimensions.thumbnails.song
    val thumbnailSizePx = thumbnailSizeDp.px

    var sortBy by rememberPreference(songSortByKey, SongSortBy.DateAdded)
    var sortOrder by rememberPreference(songSortOrderKey, SortOrder.Descending)

    var items by persistList<Song>("home/songs")
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items
        else items.filter { song ->
            song.title.contains(searchQuery, ignoreCase = true) ||
                (song.artistsText?.contains(searchQuery, ignoreCase = true) == true)
        }
    }

    LaunchedEffect(sortBy, sortOrder) {
        Database.songs(sortBy, sortOrder).collect { items = it }
    }

    val sortOrderIconRotation by animateFloatAsState(
        targetValue = if (sortOrder == SortOrder.Ascending) 0f else 180f,
        animationSpec = tween(durationMillis = 400, easing = LinearEasing)
    )

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val lazyListState = rememberLazyListState()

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
                            //cursorBrush = SolidColor(colorPalette.text),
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
                    title = "Songs",
                    scrollBehavior = scrollBehavior,
                    bottomContent = {
                        SongsSourceSelector(
                            isLocalSelected = false,
                            onSelectOnline = {},
                            onSelectLocal = onSelectLocalMusic
                        )
                    }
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
            LazyColumn(
                state = lazyListState,
                contentPadding = mergedPadding,
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "songs-section") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        SectionHeader(
                            title = if (isSearching) "Search results" else "Your songs",
                            subtitle = if (filteredItems.isEmpty()) "No tracks found" else "${filteredItems.size} tracks",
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
                                    icon = R.drawable.trending,
                                    color = if (sortBy == SongSortBy.PlayTime) colorPalette.text else colorPalette.textDisabled,
                                    onClick = { sortBy = SongSortBy.PlayTime }
                                )

                                HeaderIconButton(
                                    icon = R.drawable.text,
                                    color = if (sortBy == SongSortBy.Title) colorPalette.text else colorPalette.textDisabled,
                                    onClick = { sortBy = SongSortBy.Title }
                                )

                                HeaderIconButton(
                                    icon = R.drawable.time,
                                    color = if (sortBy == SongSortBy.DateAdded) colorPalette.text else colorPalette.textDisabled,
                                    onClick = { sortBy = SongSortBy.DateAdded }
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
                    item(key = "empty") {
                        BasicText(
                            text = if (isSearching) "No matching songs found." else "No songs yet. Search for music to start your library.",
                            style = typography.xs.secondary.center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp)
                        )
                    }
                }

                itemsIndexed(
                    items = filteredItems,
                    key = { index, song -> "${song.id}_$index" },
                    contentType = { _, _ -> "song" }
                ) { index, song ->
                    SongItem(
                        song = song,
                        thumbnailSizePx = thumbnailSizePx,
                        thumbnailSizeDp = thumbnailSizeDp,
                        onThumbnailContent = if (sortBy == SongSortBy.PlayTime && !isSearching) ({
                            BasicText(
                                text = song.formattedTotalPlayTime,
                                style = typography.xxs.semiBold.center.color(colorPalette.onOverlay),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, colorPalette.overlay)
                                        ),
                                        shape = thumbnailShape
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .align(Alignment.BottomCenter)
                            )
                        }) else null,
                        modifier = Modifier
                            .animatedCombinedClickable(
                                onLongClick = {
                                    menuState.display {
                                        InHistoryMediaItemMenu(
                                            song = song,
                                            onDismiss = menuState::hide
                                        )
                                    }
                                },
                                onClick = {
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayAtIndex(
                                        filteredItems.map(Song::asMediaItem).withPlayingFrom("songs", null),
                                        index
                                    )
                                }
                            )
                            .animateItem()
                    )
                }
            }

            FloatingActionsContainerWithScrollToTop(
                lazyListState = lazyListState
            )
        }
    }
}
