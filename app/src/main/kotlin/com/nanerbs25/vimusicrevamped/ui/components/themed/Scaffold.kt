package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColor
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.with
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.semiBold

@ExperimentalAnimationApi
@Composable
fun Scaffold(
    topIconButtonId: Int? = null,
    onTopIconButtonClick: () -> Unit = {},
    tabIndex: Int,
    onTabChanged: (Int) -> Unit,
    tabColumnContent: @Composable RowScope.(@Composable (Int, String, Int) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    showTabs: Boolean = true,
    content: @Composable AnimatedVisibilityScope.(Int) -> Unit
) {
    val (colorPalette) = LocalAppearance.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val horizontalInsets = windowInsets
        .only(WindowInsetsSides.Horizontal)
        .asPaddingValues()
    val headerLeading: (@Composable () -> Unit)? = topIconButtonId?.let { iconId ->
        {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTopIconButtonClick)
            ) {
                Image(
                    painter = painterResource(iconId),
                    contentDescription = "Back",
                    colorFilter = ColorFilter.tint(colorPalette.text),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
    val pageTabsContent: @Composable () -> Unit = {
        TopNavigationBar(
            tabIndex = tabIndex,
            onTabChanged = onTabChanged,
            tabRowContent = tabColumnContent,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontalInsets)
        )
    }

    Box(
        modifier = modifier
            .background(colorPalette.background0)
            .fillMaxSize()
    ) {
        CompositionLocalProvider(
            LocalScaffoldHeaderLeading provides headerLeading,
            LocalScaffoldPageTabsHeight provides if (showTabs) 56.dp else 0.dp,
            LocalScaffoldPageTabsContent provides null,
            LocalPlayerAwareWindowInsets provides windowInsets
        ) {
            AnimatedContent(
                targetState = tabIndex,
                transitionSpec = { fadeIn(tween(180)) with fadeOut(tween(150)) },
                modifier = Modifier
                    .fillMaxSize(),
                content = { currentTabIndex ->
                    val animatedContentScope = this
                    CompositionLocalProvider(
                        LocalScaffoldPageTabsContent provides
                            if (showTabs && currentTabIndex == tabIndex) pageTabsContent else null
                    ) {
                        animatedContentScope.content(currentTabIndex)
                    }
                }
            )
        }
    }
}

@Composable
private fun TopNavigationBar(
    tabIndex: Int,
    onTabChanged: (Int) -> Unit,
    tabRowContent: @Composable RowScope.(@Composable (Int, String, Int) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val transition = updateTransition(targetState = tabIndex, label = "TopNavigationTabs")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(colorPalette.background0)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
        ) {
            tabRowContent { index, title, _ ->
                val isSelected = tabIndex == index
                val textColor by transition.animateColor(label = "TopTabTextColor") {
                    if (it == index) colorPalette.text else colorPalette.textSecondary
                }
                val indicatorColor by transition.animateColor(label = "TopTabIndicatorColor") {
                    if (it == index) colorPalette.accent else Color.Transparent
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onTabChanged(index) }
                        .padding(horizontal = 12.dp)
                        .height(48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        BasicText(
                            text = title,
                            style = (if (isSelected) typography.s.semiBold else typography.s.medium)
                                .color(textColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(30.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                }
            }
        }
    }
}
