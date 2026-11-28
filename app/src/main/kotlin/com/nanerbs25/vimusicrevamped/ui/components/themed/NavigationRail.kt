package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.navigationRail
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.isLandscape
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.semiBold

@Composable
inline fun NavigationRail(
    topIconButtonId: Int,
    noinline onTopIconButtonClick: () -> Unit,
    tabIndex: Int,
    crossinline onTabIndexChanged: (Int) -> Unit,
    content: @Composable ColumnScope.(@Composable (Int, String, Int) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current

    val isLandscape = isLandscape

    val paddingValues = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
        .asPaddingValues()

    val railColor = colorPalette.navigationRail
    val railWidth = if (isLandscape) Dimensions.navigationRailWidthLandscape else Dimensions.navigationRailWidth
    val activeIndicatorColor = lerp(railColor, colorPalette.accent, if (colorPalette.isDark) 0.30f else 0.18f)
    val topButtonContainerColor = lerp(railColor, colorPalette.accent, if (colorPalette.isDark) 0.18f else 0.12f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxHeight()
            .width(railWidth)
            .background(railColor)
            .verticalScroll(rememberScrollState())
            .padding(paddingValues)
            .padding(vertical = 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(topButtonContainerColor)
                .clickable(onClick = onTopIconButtonClick)
        ) {
            Image(
                painter = painterResource(topIconButtonId),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorPalette.text),
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.width(railWidth)
        ) {
            val transition = updateTransition(targetState = tabIndex, label = "NavigationRailTab")

            content { index, text, icon ->
                val isSelected = tabIndex == index

                val indicatorColor by transition.animateColor(label = "IndicatorColor") {
                    if (it == index) activeIndicatorColor else Color.Transparent
                }

                val iconColor by transition.animateColor(label = "IconColor") {
                    if (it == index) colorPalette.text else colorPalette.textSecondary
                }

                val labelColor by transition.animateColor(label = "LabelColor") {
                    if (it == index) colorPalette.text else colorPalette.textSecondary
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .width(railWidth)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onTabIndexChanged(index) }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 56.dp, height = 32.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    ) {
                        Image(
                            painter = painterResource(icon),
                            contentDescription = text,
                            colorFilter = ColorFilter.tint(iconColor),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    BasicText(
                        text = text,
                        style = (if (isSelected) typography.xxs.semiBold else typography.xxs.medium)
                            .center
                            .color(labelColor),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}
