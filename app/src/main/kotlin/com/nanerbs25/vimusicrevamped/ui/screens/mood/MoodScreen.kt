package com.nanerbs25.vimusicrevamped.ui.screens.mood

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.components.ShimmerHost
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderPlaceholder
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderScrollProvider
import com.nanerbs25.vimusicrevamped.ui.components.themed.Scaffold
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextPlaceholder
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItem
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.items.ArtistItem
import com.nanerbs25.vimusicrevamped.ui.items.PlaylistItem
import com.nanerbs25.vimusicrevamped.ui.screens.albumRoute
import com.nanerbs25.vimusicrevamped.ui.screens.artistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.playlistRoute
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.PureBlackColorPalette
import com.nanerbs25.vimusicrevamped.ui.styling.accentContainer
import com.nanerbs25.vimusicrevamped.ui.styling.onAccentContainer
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.valentinilk.shimmer.shimmer
import it.vfsfitvnm.compose.persist.PersistMapCleanup
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.requests.BrowseResult
import it.vfsfitvnm.innertube.requests.browse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun MoodScreen(
    browseId: String,
    params: String?,
    onBack: () -> Unit = {}
) {
    val saveableStateHolder = rememberSaveableStateHolder()

    PersistMapCleanup(tagPrefix = "playlist/mood/")

    Scaffold(
        topIconButtonId = R.drawable.chevron_back,
        onTopIconButtonClick = onBack,
        tabIndex = 0,
        onTabChanged = { },
        tabColumnContent = { }
    ) { currentTabIndex ->
        saveableStateHolder.SaveableStateProvider(key = currentTabIndex) {
            MoodList(browseId = browseId, params = params)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MoodList(
    browseId: String,
    params: String?,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val layoutDirection = LocalLayoutDirection.current

    var moodPage by persist<Result<BrowseResult>?>(
        tag = "playlist/mood/$browseId${params?.let { "/$it" }.orEmpty()}"
    )

    LaunchedEffect(browseId, params, moodPage) {
        if (moodPage != null) return@LaunchedEffect
        moodPage = withContext(Dispatchers.IO) {
            Innertube.browse(BrowseBody(browseId = browseId, params = params))
        }
    }

    val lazyListState = rememberLazyListState()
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

    val listContentPadding = PaddingValues(
        end = endInset,
        bottom = bottomInset + Dimensions.sectionTopSpacing
    )

    val rowContentPadding = PaddingValues(
        start = Dimensions.screenHorizontalPadding,
        end = Dimensions.screenHorizontalPadding + endInset
    )

    val sectionTextModifier = Modifier
        .fillMaxWidth()
        .padding(
            start = Dimensions.screenHorizontalPadding,
            end = Dimensions.screenHorizontalPadding + endInset,
            top = Dimensions.sectionTopSpacing,
            bottom = Dimensions.sectionBottomSpacing
        )

    val backdropBrush = remember(colorPalette) {
        val topTint = when {
            colorPalette === PureBlackColorPalette -> colorPalette.background0
            colorPalette.isDark -> lerp(colorPalette.background0, colorPalette.accent, 0.14f)
            else -> lerp(colorPalette.background0, colorPalette.accent, 0.08f)
        }
        Brush.verticalGradient(
            0.0f to topTint,
            0.35f to colorPalette.background0,
            1.0f to colorPalette.background0
        )
    }

    val albumThumbnailSizeDp = Dimensions.thumbnails.album
    val albumThumbnailSizePx = albumThumbnailSizeDp.px

    moodPage?.getOrNull()?.let { moodResult ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(backdropBrush)
        ) {
            LazyColumn(
                state = lazyListState,
                contentPadding = listContentPadding,
                modifier = Modifier.fillMaxSize()
            ) {
                stickyHeader(
                    key = "header",
                    contentType = 0
                ) {
                    HeaderScrollProvider(lazyListState = lazyListState) {
                        Header(
                            title = moodResult.title ?: "Mood",
                            lazyListState = lazyListState,
                            topInset = topInset
                        )
                    }
                }

                moodResult.items.forEachIndexed { sectionIndex, item ->
                    val sectionKey = "${sectionIndex}_${item.title.orEmpty()}"

                    if (!item.title.isNullOrBlank()) {
                        item(key = "${sectionKey}_title") {
                            Text(
                                text = item.title.orEmpty(),
                                style = typography.l.semiBold.color(colorPalette.text),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = sectionTextModifier
                            )
                        }
                    }

                    item(key = "${sectionKey}_list") {
                        LazyRow(
                            contentPadding = rowContentPadding,
                            horizontalArrangement = Arrangement.spacedBy(Dimensions.sectionContentSpacing)
                        ) {
                            items(
                                items = item.items.distinctBy { it.key },
                                key = { it.key }
                            ) { childItem ->
                                when (childItem) {
                                    is Innertube.AlbumItem -> AlbumItem(
                                        album = childItem,
                                        thumbnailSizeDp = albumThumbnailSizeDp,
                                        thumbnailSizePx = albumThumbnailSizePx,
                                        alternative = true,
                                        modifier = Modifier.animatedClickable(onClick = {
                                            childItem.info?.endpoint?.browseId
                                                ?.takeIf(String::isNotBlank)
                                                ?.let(albumRoute::global)
                                        })
                                    )

                                    is Innertube.ArtistItem -> ArtistItem(
                                        artist = childItem,
                                        thumbnailSizeDp = albumThumbnailSizeDp,
                                        thumbnailSizePx = albumThumbnailSizePx,
                                        modifier = Modifier.animatedClickable(onClick = {
                                            childItem.info?.endpoint?.browseId
                                                ?.takeIf(String::isNotBlank)
                                                ?.let(artistRoute::global)
                                        })
                                    )

                                    is Innertube.PlaylistItem -> PlaylistItem(
                                        playlist = childItem,
                                        thumbnailSizeDp = albumThumbnailSizeDp,
                                        thumbnailSizePx = albumThumbnailSizePx,
                                        alternative = true,
                                        modifier = Modifier.animatedClickable(onClick = {
                                            childItem.info?.endpoint?.browseId
                                                ?.takeIf(String::isNotBlank)
                                                ?.let(playlistRoute::global)
                                        })
                                    )

                                    else -> {}
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionsContainerWithScrollToTop(lazyListState = lazyListState)
        }
    } ?: moodPage?.exceptionOrNull()?.let {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier
                .fillMaxSize()
                .background(colorPalette.background0)
                .padding(
                    top = topInset + Dimensions.headerContentPadding,
                    bottom = bottomInset,
                    start = Dimensions.pageHorizontalPadding,
                    end = Dimensions.pageHorizontalPadding + endInset
                )
        ) {
            Text(
                text = "Couldn't load mood content",
                style = typography.s.secondary.center
            )
            Spacer(modifier = Modifier.height(Dimensions.sectionContentSpacing))
            FilledTonalButton(
                onClick = { moodPage = null },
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
    } ?: ShimmerHost(
        modifier = modifier
            .fillMaxSize()
            .background(colorPalette.background0)
            .padding(bottom = bottomInset, end = endInset)
    ) {
        HeaderPlaceholder(
            topInset = topInset,
            modifier = Modifier.shimmer()
        )
        repeat(4) {
            TextPlaceholder(modifier = sectionTextModifier)
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.sectionContentSpacing),
                modifier = Modifier.padding(start = Dimensions.screenHorizontalPadding)
            ) {
                repeat(4) {
                    AlbumItemPlaceholder(
                        thumbnailSizeDp = albumThumbnailSizeDp,
                        alternative = true
                    )
                }
            }
        }
    }
}