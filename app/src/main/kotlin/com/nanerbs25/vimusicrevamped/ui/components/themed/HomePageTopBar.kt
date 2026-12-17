package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.semiBold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomePageTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    containerColor: Color? = null,
    scrolledContainerColor: Color? = null,
    titleContentColor: Color? = null,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
) {
    val (colorPalette, typography) = LocalAppearance.current

    val topBarBase = colorPalette.background1
    val topBarGradient = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to topBarBase.copy(alpha = 1.0f),
            0.80f to topBarBase.copy(alpha = 0.85f),
            1.00f to Color.Transparent
        )
    )

    val resolvedTitleColor = titleContentColor ?: colorPalette.text

    TopAppBar(
        title = {
            ScrollingText(
                text = title,
                style = typography.l.semiBold.copy(color = resolvedTitleColor),
                maxLines = 1
            )
        },
        navigationIcon = {
            navigationIcon?.invoke()
        },
        actions = {
            actions?.invoke(this)
        },
        windowInsets = windowInsets,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            navigationIconContentColor = colorPalette.text,
            titleContentColor = resolvedTitleColor,
            actionIconContentColor = colorPalette.text
        ),
        modifier = modifier.background(topBarGradient)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LargeHeaderTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    containerColor: Color? = null,
    scrolledContainerColor: Color? = null,
    titleContentColor: Color? = null,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
) {
    val (colorPalette, typography) = LocalAppearance.current

    val topBarBase = colorPalette.background0
    val topBarGradient = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to topBarBase.copy(alpha = 1.0f),
            0.80f to topBarBase.copy(alpha = 0.85f),
            1.00f to Color.Transparent
        )
    )

    val resolvedTitleColor = titleContentColor ?: colorPalette.text

    LargeTopAppBar(
        title = {
            ScrollingText(
                text = title,
                style = typography.xxl.semiBold.copy(color = resolvedTitleColor),
                maxLines = 1
            )
        },
        navigationIcon = {
            navigationIcon?.invoke()
        },
        actions = {
            actions?.invoke(this)
        },
        windowInsets = windowInsets,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            navigationIconContentColor = colorPalette.text,
            titleContentColor = resolvedTitleColor,
            actionIconContentColor = colorPalette.text
        ),
        modifier = modifier.background(topBarGradient)
    )
}
