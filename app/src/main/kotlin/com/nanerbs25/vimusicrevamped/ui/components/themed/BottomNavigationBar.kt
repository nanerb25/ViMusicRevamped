package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.semiBold

val BottomNavigationBarHeight = 80.dp
val TabletPortraitBottomNavigationBarHeight = 80.dp

private val BottomNavigationItems = listOf(
    BottomNavigationItemData(0, "Home", R.drawable.sparkles),
    BottomNavigationItemData(1, "Songs", R.drawable.musical_notes),
    BottomNavigationItemData(2, "Library", R.drawable.library),
    BottomNavigationItemData(3, "Settings", R.drawable.settings)
)

@Stable
class BottomNavigationState {
    var selectedIndex by mutableStateOf(0)
    private var selectionHandler: (Int) -> Unit = {}

    fun select(index: Int) = selectionHandler(index)

    fun setSelectionHandler(handler: (Int) -> Unit) {
        selectionHandler = handler
    }
}

@Composable
fun BottomNavigationBar(
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    visibleFraction: Float = 1f,
    visibleFractionProvider: (() -> Float)? = null,
    modifier: Modifier = Modifier,
    isTabletPortrait: Boolean = false
) {
    val fractionProvider = visibleFractionProvider ?: { visibleFraction }
    // derivedStateOf only invalidates composition when crossing the visibility
    // threshold, not for every intermediate drag fraction.
    val isVisible by remember(fractionProvider) {
        derivedStateOf { fractionProvider() > 0.01f }
    }
    if (!isVisible) return

    val (colorPalette, typography) = LocalAppearance.current
    val railColor = androidx.compose.ui.graphics.lerp(
        colorPalette.background0,
        colorPalette.background1,
        0.45f
    )

    NavigationBar(
        containerColor = railColor,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                // Read drag progress in the layer phase. This updates only the layer
                // properties instead of recomposing NavigationBar and all its items.
                val fraction = fractionProvider().coerceIn(0f, 1f)
                alpha = fraction
                translationY = (1f - fraction) * size.height
            }
    ) {
        BottomNavigationItems.forEach { item ->
            val isSelected = selectedIndex == item.index
            NavigationBarItem(
                selected = isSelected,
                onClick = { onItemSelected(item.index) },
                icon = {
                    Image(
                        painter = painterResource(item.icon),
                        contentDescription = item.label,
                        colorFilter = ColorFilter.tint(
                            if (isSelected) colorPalette.text else colorPalette.textSecondary
                        ),
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    BasicText(
                        text = item.label,
                        style = (if (isSelected) typography.xxs.semiBold else typography.xxs.medium)
                            .center
                            .color(if (isSelected) colorPalette.text else colorPalette.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Composable
fun AdaptiveNavigationBar(
    isTabletLandscape: Boolean,
    isTabletPortrait: Boolean = false,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    visibleFraction: Float = 1f,
    visibleFractionProvider: (() -> Float)? = null,
    modifier: Modifier = Modifier
) {
    val fractionProvider = visibleFractionProvider ?: { visibleFraction }
    // Keep the navigation slot out of layout while fully collapsed, but only
    // recompose when visibility crosses the threshold.
    val isVisible by remember(fractionProvider) {
        derivedStateOf { fractionProvider() > 0.01f }
    }
    if (!isVisible) return

    if (isTabletLandscape) {
        AdaptiveNavigationRail(
            selectedIndex = selectedIndex,
            onItemSelected = onItemSelected,
            visibleFractionProvider = fractionProvider,
            modifier = modifier
        )
    } else {
        BottomNavigationBar(
            selectedIndex = selectedIndex,
            onItemSelected = onItemSelected,
            visibleFractionProvider = fractionProvider,
            modifier = modifier,
            isTabletPortrait = isTabletPortrait
        )
    }
}

@Composable
private fun AdaptiveNavigationRail(
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    visibleFraction: Float = 1f,
    visibleFractionProvider: (() -> Float)? = null,
    modifier: Modifier = Modifier
) {
    val fractionProvider = visibleFractionProvider ?: { visibleFraction }
    val isVisible by remember(fractionProvider) {
        derivedStateOf { fractionProvider() > 0.01f }
    }
    if (!isVisible) return

    val (colorPalette, typography) = LocalAppearance.current
    val paddingValues = WindowInsets.systemBars
        .only(WindowInsetsSides.Top + WindowInsetsSides.Start)
        .asPaddingValues()
    val transition = updateTransition(targetState = selectedIndex, label = "AdaptiveNavigationRail")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxHeight()
            .width(Dimensions.navigationRailWidthLandscape)
            .graphicsLayer {
                // As above, keep rapidly changing drag progress out of composition.
                val fraction = fractionProvider().coerceIn(0f, 1f)
                alpha = fraction
                translationX = -(1f - fraction) * size.width
            }
            .verticalScroll(rememberScrollState())
            .padding(paddingValues)
            .padding(vertical = 16.dp)
    ) {
        BottomNavigationItems.forEach { item ->
            val isSelected = selectedIndex == item.index
            val indicatorColor by transition.animateColor(label = "RailIndicatorColor") {
                if (it == item.index) {
                    androidx.compose.ui.graphics.lerp(
                        colorPalette.background0,
                        colorPalette.accent,
                        if (colorPalette.isDark) 0.30f else 0.18f
                    )
                } else Color.Transparent
            }
            val iconColor by transition.animateColor(label = "RailIconColor") {
                if (it == item.index) colorPalette.text else colorPalette.textSecondary
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onItemSelected(item.index) }
                    .padding(vertical = 4.dp, horizontal = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 56.dp, height = 36.dp)
                        .clip(CircleShape)
                        .background(indicatorColor)
                ) {
                    Image(
                        painter = painterResource(item.icon),
                        contentDescription = item.label,
                        colorFilter = ColorFilter.tint(iconColor),
                        modifier = Modifier.size(22.dp)
                    )
                }
                BasicText(
                    text = item.label,
                    style = (if (isSelected) typography.xxs.semiBold else typography.xxs.medium)
                        .center
                        .color(if (isSelected) colorPalette.text else colorPalette.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class BottomNavigationItemData(
    val index: Int,
    val label: String,
    val icon: Int
)
