package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.shimmer

val LocalHeaderTranslateWithScroll = staticCompositionLocalOf { true }
val LocalHeaderCollapseFraction = staticCompositionLocalOf { 0f }
val LocalScaffoldHeaderLeading = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }
val LocalScaffoldPageTabsHeight = staticCompositionLocalOf { 0.dp }
val LocalScaffoldPageTabsContent = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }

@Composable
fun HeaderScrollProvider(
    @Suppress("UNUSED_PARAMETER") scrollState: ScrollState? = null,
    @Suppress("UNUSED_PARAMETER") lazyListState: LazyListState? = null,
    @Suppress("UNUSED_PARAMETER") lazyGridState: LazyGridState? = null,
    content: @Composable () -> Unit,
) {
    content()
}

/** Material 3 MediumTopAppBar with dynamic title scaling and marquee overflow support. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Header(
    title: String,
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
    lazyListState: LazyListState? = null,
    lazyGridState: LazyGridState? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    topInset: Dp = 0.dp,
    translateWithScroll: Boolean = true,
    expandedHeight: Dp = Dimensions.headerHeight,
    leadingContent: (@Composable () -> Unit)? = null,
    backgroundContent: (@Composable () -> Unit)? = null,
    bottomContent: (@Composable () -> Unit)? = null,
    bottomContentHeight: Dp = 64.dp,
    windowInsets: WindowInsets? = null,
    colors: TopAppBarColors? = null,
    actionsContent: @Composable RowScope.() -> Unit = {},
) {
    val typography = LocalAppearance.current.typography
    val collapsedFraction = scrollBehavior?.state?.collapsedFraction ?: 0f
    val expandedStyle = remember(typography) {
        typography.xxl.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
    val collapsedStyle = remember(typography) {
        typography.m.copy(fontWeight = FontWeight.Medium)
    }
    val titleStyle = lerp(expandedStyle, collapsedStyle, collapsedFraction)

    Header(
        modifier = modifier,
        scrollState = scrollState,
        lazyListState = lazyListState,
        lazyGridState = lazyGridState,
        scrollBehavior = scrollBehavior,
        topInset = topInset,
        translateWithScroll = translateWithScroll,
        expandedHeight = expandedHeight,
        leadingContent = leadingContent,
        backgroundContent = backgroundContent,
        bottomContent = bottomContent,
        bottomContentHeight = bottomContentHeight,
        windowInsets = windowInsets,
        colors = colors,
        titleContent = {
            ScrollingText(
                text = title,
                style = titleStyle,
                maxLines = 1,
            )
        },
        actionsContent = actionsContent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Header(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") scrollState: ScrollState? = null,
    @Suppress("UNUSED_PARAMETER") lazyListState: LazyListState? = null,
    @Suppress("UNUSED_PARAMETER") lazyGridState: LazyGridState? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    topInset: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") translateWithScroll: Boolean = true,
    @Suppress("UNUSED_PARAMETER") expandedHeight: Dp = Dimensions.headerHeight,
    leadingContent: (@Composable () -> Unit)? = null,
    backgroundContent: (@Composable () -> Unit)? = null,
    bottomContent: (@Composable () -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") bottomContentHeight: Dp = 64.dp,
    windowInsets: WindowInsets? = null,
    colors: TopAppBarColors? = null,
    titleContent: @Composable () -> Unit,
    actionsContent: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalAppearance.current.colorPalette
    val headerLeading = leadingContent ?: LocalScaffoldHeaderLeading.current
    val pageTabsContent = LocalScaffoldPageTabsContent.current
    val collapsedFraction = scrollBehavior?.state?.collapsedFraction ?: 0f

    val resolvedColors = colors ?: TopAppBarDefaults.mediumTopAppBarColors(
        containerColor = if (backgroundContent != null) Color.Transparent else palette.background0,
        scrolledContainerColor = palette.background1,
        navigationIconContentColor = palette.text,
        titleContentColor = palette.text,
        actionIconContentColor = palette.text,
    )
    val resolvedInsets = when {
        windowInsets != null -> windowInsets
        topInset > 0.dp -> WindowInsets(top = topInset)
        else -> TopAppBarDefaults.windowInsets
    }

    CompositionLocalProvider(LocalHeaderCollapseFraction provides collapsedFraction) {
        Column(modifier = modifier.fillMaxWidth()) {
            if (backgroundContent != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.matchParentSize()) {
                        backgroundContent()
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            palette.background0.copy(alpha = 0.92f),
                                        )
                                    )
                                )
                        )
                    }

                    MediumTopAppBar(
                        title = titleContent,
                        navigationIcon = { headerLeading?.invoke() },
                        actions = actionsContent,
                        modifier = Modifier.fillMaxWidth(),
                        windowInsets = resolvedInsets,
                        colors = resolvedColors,
                        scrollBehavior = scrollBehavior,
                    )
                }
            } else {
                MediumTopAppBar(
                    title = titleContent,
                    navigationIcon = { headerLeading?.invoke() },
                    actions = actionsContent,
                    modifier = Modifier.fillMaxWidth(),
                    windowInsets = resolvedInsets,
                    colors = resolvedColors,
                    scrollBehavior = scrollBehavior,
                )
            }

            pageTabsContent?.invoke()
            bottomContent?.invoke()
        }
    }
}

/** Skeleton header matching MediumTopAppBar geometry. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeaderPlaceholder(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") scrollState: ScrollState? = null,
    @Suppress("UNUSED_PARAMETER") lazyListState: LazyListState? = null,
    @Suppress("UNUSED_PARAMETER") lazyGridState: LazyGridState? = null,
    topInset: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") expandedHeight: Dp = Dimensions.headerHeight,
) {
    val palette = LocalAppearance.current.colorPalette
    val leading = LocalScaffoldHeaderLeading.current
    val tabs = LocalScaffoldPageTabsContent.current
    val resolvedInsets = if (topInset > 0.dp) WindowInsets(top = topInset) else TopAppBarDefaults.windowInsets

    Column(modifier = modifier.fillMaxWidth()) {
        MediumTopAppBar(
            title = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.46f)
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.shimmer)
                )
            },
            navigationIcon = { leading?.invoke() },
            actions = {},
            modifier = Modifier.fillMaxWidth(),
            windowInsets = resolvedInsets,
            colors = TopAppBarDefaults.mediumTopAppBarColors(
                containerColor = palette.background0,
                scrolledContainerColor = palette.background1,
                navigationIconContentColor = palette.text,
                titleContentColor = palette.text,
                actionIconContentColor = palette.text,
            ),
        )

        tabs?.invoke()
    }
}

@Composable
fun rememberMergedPadding(innerPadding: PaddingValues): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    val playerBottomInset = LocalPlayerAwareWindowInsets.current
        .asPaddingValues()
        .calculateBottomPadding()

    return PaddingValues(
        start = innerPadding.calculateStartPadding(layoutDirection),
        top = innerPadding.calculateTopPadding(),
        end = innerPadding.calculateEndPadding(layoutDirection),
        bottom = maxOf(innerPadding.calculateBottomPadding(), playerBottomInset),
    )
}