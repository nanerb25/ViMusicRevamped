package com.nanerbs25.vimusicrevamped.ui.screens.mood

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.ui.components.ShimmerHost
import com.nanerbs25.vimusicrevamped.ui.components.themed.SectionHeader
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextPlaceholder
import com.nanerbs25.vimusicrevamped.ui.screens.home.MoodItem
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.accentContainer
import com.nanerbs25.vimusicrevamped.ui.styling.onAccentContainer
import com.nanerbs25.vimusicrevamped.ui.styling.shimmer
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

private const val DEFAULT_BROWSE_ID = "FEmusic_moods_and_genres"

@Composable
fun MoreMoodsList(
    onMoodClick: (mood: Innertube.Mood.Item) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 3
) {
    val (colorPalette, typography) = LocalAppearance.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val layoutDirection = LocalLayoutDirection.current

    var moodsPage by persist<Result<BrowseResult>?>(tag = "more_moods/list")
    val data by remember {
        derivedStateOf {
            moodsPage?.getOrNull()?.items?.map {
                it.title.orEmpty() to it.items.filterIsInstance<Innertube.Mood.Item>()
            }
        }
    }

    LaunchedEffect(moodsPage) {
        if (moodsPage != null) return@LaunchedEffect

        moodsPage = withContext(Dispatchers.IO) {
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

    val error = moodsPage?.exceptionOrNull()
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
                text = "Couldn't load moods & genres",
                style = typography.s.secondary.center
            )
            Spacer(modifier = Modifier.height(Dimensions.sectionContentSpacing))
            FilledTonalButton(
                onClick = { moodsPage = null },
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
        columns = GridCells.Fixed(columns),
        contentPadding = gridPadding,
        horizontalArrangement = Arrangement.spacedBy(Dimensions.sectionContentSpacing),
        verticalArrangement = Arrangement.spacedBy(Dimensions.sectionContentSpacing),
        modifier = modifier
            .background(colorPalette.background0)
            .fillMaxSize()
    ) {
        data?.let { page ->
            page.forEachIndexed { i, pair ->
                val title = pair.first
                val moods = pair.second
                val subtitleText = when (i) {
                    0 -> "Music tailored to every feeling, activity, and daily moment"
                    else -> "Explore musical styles from pop to electronic and beyond"
                }

                item(
                    key = "header:$i,$title",
                    span = { GridItemSpan(columns) }
                ) {
                    SectionHeader(
                        title = title,
                        subtitle = subtitleText,
                        horizontalPadding = false
                    )
                }

                itemsIndexed(
                    items = moods,
                    key = { j, item -> "item:$j,${item.key}" }
                ) { _, mood ->
                    MoodItem(
                        mood = mood,
                        onClick = {
                            if (!mood.endpoint.browseId.isNullOrBlank()) {
                                onMoodClick(mood)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (moodsPage == null) {
            item(
                key = "placeholder:header",
                span = { GridItemSpan(columns) }
            ) {
                ShimmerHost(modifier = Modifier.fillMaxWidth()) {
                    TextPlaceholder(modifier = Modifier.padding(vertical = Dimensions.itemsVerticalPadding))
                }
            }

            items(
                count = columns * 4,
                key = { "placeholder:tile:$it" }
            ) {
                ShimmerHost(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(Dimensions.cardCornerRadius))
                            .background(colorPalette.shimmer)
                    )
                }
            }
        }
    }
}