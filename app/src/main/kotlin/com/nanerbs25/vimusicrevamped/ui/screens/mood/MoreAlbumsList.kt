package com.nanerbs25.vimusicrevamped.ui.screens.mood

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.ui.components.ShimmerHost
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItem
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.accentContainer
import com.nanerbs25.vimusicrevamped.ui.styling.onAccentContainer
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.requests.BrowseResult
import it.vfsfitvnm.innertube.requests.browse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val DEFAULT_BROWSE_ID = "FEmusic_new_releases_albums"

@Composable
fun MoreAlbumsList(
    onAlbumClick: (browseId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val layoutDirection = LocalLayoutDirection.current

    var albumsPage by persist<Result<BrowseResult>?>(tag = "more_albums/list")
    val data by remember {
        derivedStateOf {
            albumsPage
                ?.getOrNull()
                ?.items
                ?.firstOrNull()
                ?.items
                ?.filterIsInstance<Innertube.AlbumItem>()
        }
    }

    val albumThumbnailSizeDp = 140.dp
    val albumThumbnailSizePx = albumThumbnailSizeDp.px

    LaunchedEffect(albumsPage) {
        if (albumsPage != null) return@LaunchedEffect

        albumsPage = withContext(Dispatchers.IO) {
            Innertube.browse(BrowseBody(browseId = DEFAULT_BROWSE_ID))
        }
    }

    val topInset = windowInsets
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()

    val endInset = windowInsets
        .only(WindowInsetsSides.End)
        .asPaddingValues()
        .calculateEndPadding(layoutDirection)

    val bottomInset = windowInsets
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    val gridPadding = PaddingValues(
        start = Dimensions.screenHorizontalPadding,
        end = Dimensions.screenHorizontalPadding + endInset,
        top = Dimensions.itemsVerticalPadding,
        bottom = bottomInset + Dimensions.sectionTopSpacing
    )

    val error = albumsPage?.exceptionOrNull()
    if (error != null && data == null) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier
                .fillMaxSize()
                .background(colorPalette.background0)
                .padding(gridPadding)
        ) {
            Text(
                text = "Couldn't load new releases",
                style = typography.s.secondary.center
            )
            Spacer(modifier = Modifier.height(Dimensions.sectionContentSpacing))
            FilledTonalButton(
                onClick = { albumsPage = null },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colorPalette.accentContainer,
                    contentColor = colorPalette.onAccentContainer
                )
            ) {
                Text(
                    text = "Retry",
                    style = typography.xs.semiBold
                )
            }
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = albumThumbnailSizeDp),
        contentPadding = gridPadding,
        horizontalArrangement = Arrangement.spacedBy(Dimensions.sectionContentSpacing),
        verticalArrangement = Arrangement.spacedBy(Dimensions.sectionContentSpacing),
        modifier = modifier
            .background(colorPalette.background0)
            .fillMaxSize()
    ) {
        data?.let { page ->
            itemsIndexed(
                items = page,
                key = { i, item -> "item:$i,${item.key}" }
            ) { _, album ->
                AlbumItem(
                    album = album,
                    thumbnailSizePx = albumThumbnailSizePx,
                    thumbnailSizeDp = albumThumbnailSizeDp,
                    alternative = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animatedClickable {
                            onAlbumClick(album.key)
                        }
                )
            }
        }

        if (albumsPage == null) {
            items(
                count = 12,
                key = { "placeholder:$it" }
            ) {
                ShimmerHost(modifier = Modifier.fillMaxWidth()) {
                    AlbumItemPlaceholder(
                        thumbnailSizeDp = albumThumbnailSizeDp,
                        alternative = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}