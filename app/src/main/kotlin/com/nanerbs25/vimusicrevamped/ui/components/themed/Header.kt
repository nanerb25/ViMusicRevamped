package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.navigationRail
import com.nanerbs25.vimusicrevamped.ui.styling.shimmer
import com.nanerbs25.vimusicrevamped.utils.medium
import kotlin.random.Random

private data class HeaderScrollSource(
    val scrollState: ScrollState? = null,
    val lazyListState: LazyListState? = null,
    val lazyGridState: LazyGridState? = null,
)

private val LocalHeaderScrollSource = staticCompositionLocalOf { HeaderScrollSource() }

val LocalHeaderTranslateWithScroll = staticCompositionLocalOf { true }

val LocalScaffoldHeaderLeading = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }
val LocalScaffoldPageTabsHeight = staticCompositionLocalOf { 0.dp }
val LocalScaffoldPageTabsContent = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }

@Composable
fun HeaderScrollProvider(
    scrollState: ScrollState? = null,
    lazyListState: LazyListState? = null,
    lazyGridState: LazyGridState? = null,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalHeaderScrollSource provides HeaderScrollSource(
            scrollState = scrollState,
            lazyListState = lazyListState,
            lazyGridState = lazyGridState,
        ),
        content = content,
    )
}

@Composable
fun Header(
    title: String,
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
    lazyListState: LazyListState? = null,
    lazyGridState: LazyGridState? = null,
    topInset: androidx.compose.ui.unit.Dp = 0.dp,
    translateWithScroll: Boolean = true,
    expandedHeight: Dp = Dimensions.headerHeight,
    leadingContent: (@Composable () -> Unit)? = null,
    backgroundContent: (@Composable () -> Unit)? = null,
    bottomContent: (@Composable () -> Unit)? = null,
    bottomContentHeight: Dp = 64.dp,
    actionsContent: @Composable RowScope.() -> Unit = {},
) {
    val typography = LocalAppearance.current.typography

    HeaderLayout(
        modifier = modifier,
        scrollState = scrollState,
        lazyListState = lazyListState,
        lazyGridState = lazyGridState,
        topInset = topInset,
        translateWithScroll = translateWithScroll,
        expandedHeight = expandedHeight,
        leadingContent = leadingContent,
        backgroundContent = backgroundContent,
        bottomContent = bottomContent,
        bottomContentHeight = bottomContentHeight,
        titleContent = {
            val expandedStyle = typography.xxl.medium
            ScrollingText(
                text = title,
                style = expandedStyle,
                maxLines = 1
            )
        },
        actionsContent = actionsContent,
    )
}

@Composable
fun Header(
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
    lazyListState: LazyListState? = null,
    lazyGridState: LazyGridState? = null,
    topInset: androidx.compose.ui.unit.Dp = 0.dp,
    translateWithScroll: Boolean = true,
    expandedHeight: Dp = Dimensions.headerHeight,
    leadingContent: (@Composable () -> Unit)? = null,
    backgroundContent: (@Composable () -> Unit)? = null,
    bottomContent: (@Composable () -> Unit)? = null,
    bottomContentHeight: Dp = 64.dp,
    titleContent: @Composable () -> Unit,
    actionsContent: @Composable RowScope.() -> Unit,
) {
    HeaderLayout(
        modifier = modifier,
        scrollState = scrollState,
        lazyListState = lazyListState,
        lazyGridState = lazyGridState,
        topInset = topInset,
        translateWithScroll = translateWithScroll,
        expandedHeight = expandedHeight,
        leadingContent = leadingContent,
        backgroundContent = backgroundContent,
        bottomContent = bottomContent,
        bottomContentHeight = bottomContentHeight,
        titleContent = titleContent,
        actionsContent = actionsContent,
    )
}

@Composable
private fun HeaderLayout(
    modifier: Modifier,
    scrollState: ScrollState?,
    lazyListState: LazyListState?,
    lazyGridState: LazyGridState?,
    topInset: androidx.compose.ui.unit.Dp,
    translateWithScroll: Boolean,
    expandedHeight: Dp,
    leadingContent: (@Composable () -> Unit)?,
    backgroundContent: (@Composable () -> Unit)?,
    bottomContent: (@Composable () -> Unit)?,
    bottomContentHeight: Dp,
    titleContent: @Composable () -> Unit,
    actionsContent: @Composable RowScope.() -> Unit,
) {
    val localSource = LocalHeaderScrollSource.current
    val activeScrollState = scrollState ?: localSource.scrollState
    val activeLazyListState = lazyListState ?: localSource.lazyListState
    val activeLazyGridState = lazyGridState ?: localSource.lazyGridState
    val (colorPalette, typography) = LocalAppearance.current

    val collapseRangePx = with(androidx.compose.ui.platform.LocalDensity.current) {
        (expandedHeight - 64.dp).toPx().coerceAtLeast(1f)
    }
    val collapseFraction by remember(
        activeScrollState,
        activeLazyListState,
        activeLazyGridState,
        collapseRangePx,
    ) {
        derivedStateOf {
            when {
                activeScrollState != null -> activeScrollState.value / collapseRangePx
                activeLazyListState != null -> {
                    if (activeLazyListState.firstVisibleItemIndex > 0) 1f
                    else activeLazyListState.firstVisibleItemScrollOffset / collapseRangePx
                }
                activeLazyGridState != null -> {
                    if (activeLazyGridState.firstVisibleItemIndex > 0) 1f
                    else activeLazyGridState.firstVisibleItemScrollOffset / collapseRangePx
                }
                else -> 0f
            }.coerceIn(0f, 1f)
        }
    }

    val expandedStyle = typography.xxl.medium
    val collapsedStyle = typography.s.medium
    val titleScale = (
            expandedStyle.fontSize.value +
                    (collapsedStyle.fontSize.value - expandedStyle.fontSize.value) * collapseFraction
            ) / expandedStyle.fontSize.value.coerceAtLeast(1f)
    val barHeight = expandedHeight + (64.dp - expandedHeight) * collapseFraction
    val scaffoldPageTabsHeight = LocalScaffoldPageTabsHeight.current
    val scaffoldPageTabsContent = LocalScaffoldPageTabsContent.current
    val headerLeading = leadingContent ?: LocalScaffoldHeaderLeading.current
    val isExpandedArtworkHeader = backgroundContent != null || expandedHeight > Dimensions.headerHeight
    val shouldTranslate = translateWithScroll && LocalHeaderTranslateWithScroll.current

    // Keep the real header in sync with HeaderPlaceholder: fade from the page
    // background into the themed navigation surface instead of transparent black.
    val headerBackgroundColor = lerp(
        colorPalette.background0,
        colorPalette.navigationRail,
        collapseFraction,
    )
    val elevation = if (collapseFraction > 0.05f) 3.dp else 0.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(
                topInset + expandedHeight + scaffoldPageTabsHeight +
                        if (bottomContent != null) bottomContentHeight else 0.dp
            )
            .zIndex(1f)
            .then(
                if (activeScrollState != null && shouldTranslate) {
                    Modifier.graphicsLayer { translationY = activeScrollState.value.toFloat() }
                } else Modifier
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topInset + barHeight)
                .shadow(elevation)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topInset + barHeight)
                    .background(headerBackgroundColor),
            ) {
                backgroundContent?.let { content ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = 1f - collapseFraction }
                    ) {
                        content()
                    }
                }

                if (isExpandedArtworkHeader) {
                    headerLeading?.let { content ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 16.dp, top = topInset + 8.dp)
                                .size(44.dp)
                                .graphicsLayer { alpha = 1f - collapseFraction }
                        ) {
                            content()
                        }
                    }
                }
                Box(
                    contentAlignment = if (collapseFraction > 0.8f) Alignment.CenterStart else Alignment.BottomStart,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 16.dp,
                            end = 112.dp,
                            top = topInset,
                            bottom = (16.dp * (1f - collapseFraction)).coerceAtLeast(0.dp)
                        )
                        .graphicsLayer {
                            scaleX = titleScale
                            scaleY = titleScale
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f + 0.5f * (1f - collapseFraction))
                        },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val leadingFraction = if (isExpandedArtworkHeader) collapseFraction else 1f
                        headerLeading?.let { content ->
                            Box(
                                modifier = Modifier
                                    .width(44.dp * leadingFraction)
                                    .height(44.dp)
                                    .clipToBounds()
                                    .graphicsLayer { alpha = leadingFraction }
                            ) {
                                content()
                            }
                            Spacer(modifier = Modifier.width(8.dp * leadingFraction))
                        }
                        titleContent()
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(if (isExpandedArtworkHeader) Alignment.TopEnd else Alignment.CenterEnd)
                        .padding(end = 16.dp, top = topInset + (if (isExpandedArtworkHeader) 8.dp else 0.dp))
                        .heightIn(min = 24.dp),
                    content = actionsContent,
                )
            }
        }
        scaffoldPageTabsContent?.let { tabs ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = topInset + barHeight)
                    .height(scaffoldPageTabsHeight)
                    .zIndex(2f)
            ) {
                tabs()
            }
        }
        bottomContent?.let { content ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = topInset + barHeight + scaffoldPageTabsHeight)
                    .height(bottomContentHeight)
                    .zIndex(2f)
            ) {
                content()
            }
        }
    }
}

@Composable
fun HeaderPlaceholder(
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
    lazyListState: LazyListState? = null,
    lazyGridState: LazyGridState? = null,
    topInset: Dp = 0.dp,
    expandedHeight: Dp = Dimensions.headerHeight,
) {
    val (colorPalette, typography) = LocalAppearance.current
    val localSource = LocalHeaderScrollSource.current
    val activeScrollState = scrollState ?: localSource.scrollState
    val activeLazyListState = lazyListState ?: localSource.lazyListState
    val activeLazyGridState = lazyGridState ?: localSource.lazyGridState

    val collapseRangePx = with(androidx.compose.ui.platform.LocalDensity.current) {
        (expandedHeight - 64.dp).toPx().coerceAtLeast(1f)
    }
    val fraction by remember(activeScrollState, activeLazyListState, activeLazyGridState, collapseRangePx) {
        derivedStateOf {
            when {
                activeScrollState != null -> activeScrollState.value / collapseRangePx
                activeLazyListState != null -> if (activeLazyListState.firstVisibleItemIndex > 0) 1f
                else activeLazyListState.firstVisibleItemScrollOffset / collapseRangePx
                activeLazyGridState != null -> if (activeLazyGridState.firstVisibleItemIndex > 0) 1f
                else activeLazyGridState.firstVisibleItemScrollOffset / collapseRangePx
                else -> 0f
            }.coerceIn(0f, 1f)
        }
    }

    val barHeight = expandedHeight + (64.dp - expandedHeight) * fraction
    val scaffoldPageTabsHeight = LocalScaffoldPageTabsHeight.current
    val scaffoldPageTabsContent = LocalScaffoldPageTabsContent.current
    val shouldTranslate = LocalHeaderTranslateWithScroll.current
    val headerLeading = LocalScaffoldHeaderLeading.current
    val isExpandedArtworkHeader = expandedHeight > Dimensions.headerHeight
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(topInset + expandedHeight + scaffoldPageTabsHeight)
            .zIndex(1f)
            .then(
                if (activeScrollState != null && shouldTranslate) Modifier.graphicsLayer {
                    translationY = activeScrollState.value.toFloat()
                } else Modifier
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topInset + barHeight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topInset + barHeight)
                    .background(lerp(colorPalette.background0, colorPalette.navigationRail, fraction)),
            ) {
                if (isExpandedArtworkHeader) {
                    headerLeading?.let { content ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 16.dp, top = topInset + 8.dp)
                                .size(44.dp)
                                .graphicsLayer { alpha = 1f - fraction }
                        ) {
                            content()
                        }
                    }
                }
                Box(
                    contentAlignment = Alignment.BottomStart,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 112.dp, top = topInset, bottom = 16.dp * (1f - fraction))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val leadingFraction = if (isExpandedArtworkHeader) fraction else 1f
                        headerLeading?.let { content ->
                            Box(
                                modifier = Modifier
                                    .width(44.dp * leadingFraction)
                                    .height(44.dp)
                                    .clipToBounds()
                                    .graphicsLayer { alpha = leadingFraction }
                            ) { content() }
                            Spacer(modifier = Modifier.width(8.dp * leadingFraction))
                        }
                        Box(
                            modifier = Modifier
                                .background(colorPalette.shimmer)
                                .fillMaxWidth(remember { 0.25f + Random.nextFloat() * 0.5f })
                        ) {
                            BasicText(
                                text = "",
                                style = typography.xxl.medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        scaffoldPageTabsContent?.let { tabs ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = topInset + barHeight)
                    .height(scaffoldPageTabsHeight)
                    .zIndex(2f)
            ) {
                tabs()
            }
        }
    }
}

