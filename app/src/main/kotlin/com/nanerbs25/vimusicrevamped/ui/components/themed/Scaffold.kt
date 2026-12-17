package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.semiBold

private val PageTabsBarHeight = 56.dp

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
    topIconButtonContentDescription: String? = "Back",
    content: @Composable AnimatedVisibilityScope.(Int) -> Unit
) {
    val colorPalette = LocalAppearance.current.colorPalette
    val horizontalInsets = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Horizontal)
        .asPaddingValues()

    val headerLeading: (@Composable () -> Unit)? = remember(
        topIconButtonId,
        onTopIconButtonClick,
        colorPalette.text,
        topIconButtonContentDescription
    ) {
        topIconButtonId?.let { iconId ->
            {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(Dimensions.touchTarget)
                        .clip(CircleShape)
                        .animatedClickable(pressedScale = 0.92f, onClick = onTopIconButtonClick)
                ) {
                    Image(
                        painter = painterResource(iconId),
                        contentDescription = topIconButtonContentDescription,
                        colorFilter = ColorFilter.tint(colorPalette.text),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    val pageTabsContent: @Composable () -> Unit = remember(
        tabIndex,
        onTabChanged,
        tabColumnContent,
        horizontalInsets
    ) {
        {
            TopNavigationBar(
                tabIndex = tabIndex,
                onTabChanged = onTabChanged,
                tabRowContent = tabColumnContent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontalInsets)
            )
        }
    }

    Box(
        modifier = modifier
            .background(colorPalette.background0)
            .fillMaxSize()
    ) {
        CompositionLocalProvider(
            LocalScaffoldHeaderLeading provides headerLeading,
            LocalScaffoldPageTabsHeight provides if (showTabs) PageTabsBarHeight else 0.dp,
            LocalScaffoldPageTabsContent provides null
        ) {
            AnimatedContent(
                targetState = tabIndex,
                label = "ScaffoldTabContent",
                transitionSpec = {
                    (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ))
                        .togetherWith(
                            fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                    scaleOut(
                                        targetScale = 0.98f,
                                        animationSpec = tween(180, easing = FastOutSlowInEasing)
                                    )
                        )
                },
                modifier = Modifier.fillMaxSize()
            ) { currentTabIndex ->
                CompositionLocalProvider(
                    LocalScaffoldPageTabsContent provides
                            if (showTabs && currentTabIndex == tabIndex) pageTabsContent else null
                ) {
                    content(currentTabIndex)
                }
            }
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
    val appearance = LocalAppearance.current
    val colorPalette = appearance.colorPalette
    val typography = appearance.typography

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(PageTabsBarHeight)
            .background(colorPalette.background0)
            .horizontalScroll(rememberScrollState())
    ) {
        tabRowContent { index, title, _ ->
            val isSelected = tabIndex == index
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colorPalette.text else colorPalette.textSecondary,
                animationSpec = tween(durationMillis = 180),
                label = "TopTabTextColor"
            )
            val indicatorColor by animateColorAsState(
                targetValue = if (isSelected) colorPalette.accent else Color.Transparent,
                animationSpec = tween(durationMillis = 180),
                label = "TopTabIndicatorColor"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .clip(CircleShape)
                    .animatedClickable { onTabChanged(index) }
                    .padding(horizontal = 14.dp)
                    .height(Dimensions.touchTarget)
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