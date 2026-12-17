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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.nanerbs25.vimusicrevamped.ui.components.themed.rememberMergedPadding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import it.vfsfitvnm.compose.persist.persistList
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.enums.ArtistSortBy
import com.nanerbs25.vimusicrevamped.enums.SortOrder
import com.nanerbs25.vimusicrevamped.models.Artist
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.SectionHeader
import com.nanerbs25.vimusicrevamped.ui.items.ArtistItem
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.artistSortByKey
import com.nanerbs25.vimusicrevamped.utils.artistSortOrderKey
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable

@OptIn(ExperimentalMaterial3Api::class)
@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun HomeArtistList(
    onArtistClick: (Artist) -> Unit,
    onSearchClick: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    val (colorPalette, typography) = LocalAppearance.current

    var sortBy by rememberPreference(artistSortByKey, ArtistSortBy.DateAdded)
    var sortOrder by rememberPreference(artistSortOrderKey, SortOrder.Descending)

    var items by persistList<Artist>("home/artists")

    LaunchedEffect(sortBy, sortOrder) {
        Database.artists(sortBy, sortOrder).collect { items = it }
    }

    val thumbnailSizeDp = Dimensions.thumbnails.song * 2
    val thumbnailSizePx = thumbnailSizeDp.px

    val sortOrderIconRotation by animateFloatAsState(
        targetValue = if (sortOrder == SortOrder.Ascending) 0f else 180f,
        animationSpec = tween(durationMillis = 400, easing = LinearEasing)
    )

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val lazyGridState = rememberLazyGridState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorPalette.background0,
        topBar = {
            Header(
                title = "Artists",
                scrollBehavior = scrollBehavior,
                leadingContent = {
                    HeaderIconButton(icon = R.drawable.chevron_back, color = colorPalette.text, onClick = onBack)
                }
            ) {
                HeaderIconButton(
                    icon = R.drawable.search,
                    color = colorPalette.text,
                    onClick = onSearchClick
                )
                HeaderIconButton(
                    icon = R.drawable.text,
                    color = if (sortBy == ArtistSortBy.Name) colorPalette.text else colorPalette.textDisabled,
                    onClick = { sortBy = ArtistSortBy.Name }
                )

                HeaderIconButton(
                    icon = R.drawable.time,
                    color = if (sortBy == ArtistSortBy.DateAdded) colorPalette.text else colorPalette.textDisabled,
                    onClick = { sortBy = ArtistSortBy.DateAdded }
                )

                Spacer(Modifier.width(2.dp))

                HeaderIconButton(
                    icon = R.drawable.arrow_up,
                    color = colorPalette.text,
                    onClick = { sortOrder = !sortOrder },
                    modifier = Modifier.graphicsLayer { rotationZ = sortOrderIconRotation }
                )
            }
        }
    ) { innerPadding ->
        val mergedPadding = rememberMergedPadding(innerPadding)

        Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                state = lazyGridState,
                columns = GridCells.Adaptive(Dimensions.thumbnails.song * 2 + Dimensions.itemsVerticalPadding * 2),
                contentPadding = mergedPadding,
                verticalArrangement = Arrangement.spacedBy(Dimensions.itemsVerticalPadding * 2),
                horizontalArrangement = Arrangement.spacedBy(
                    space = Dimensions.itemsVerticalPadding * 2,
                    alignment = Alignment.CenterHorizontally
                ),
                modifier = Modifier
                    .background(colorPalette.background0)
                    .fillMaxSize()
            ) {
                item(key = "artists-section", span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(
                        title = "Your artists",
                        subtitle = if (items.isEmpty()) "Artists from your library will appear here" else "${items.size} artists in your library"
                    )
                }

                items(items = items.distinctBy { it.id }, key = Artist::id) { artist ->
                    ArtistItem(
                        artist = artist,
                        thumbnailSizePx = thumbnailSizePx,
                        thumbnailSizeDp = thumbnailSizeDp,
                        alternative = true,
                        modifier = Modifier
                            .animatedClickable(onClick = { onArtistClick(artist) })
                            .animateItem()
                    )
                }

                if (items.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        BasicText(
                            text = "No artists yet. Artists from your music will show here.",
                            style = typography.xs.secondary.center.copy(textAlign = TextAlign.Center),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp)
                        )
                    }
                }
            }

            FloatingActionsContainerWithScrollToTop(
                lazyGridState = lazyGridState
            )
        }
    }
}
