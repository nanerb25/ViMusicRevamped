package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.PureBlackColorPalette
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.semiBold

/** Height of the interactive navigation row, excluding system navigation insets. */
val BottomNavigationBarHeight = 64.dp

private val BottomNavigationItems = listOf(
    BottomNavigationItemData(0, "Home", R.drawable.sparkles),
    BottomNavigationItemData(1, "Discover", R.drawable.globe),
    BottomNavigationItemData(2, "Songs", R.drawable.musical_notes),
    BottomNavigationItemData(3, "Library", R.drawable.library)
)

@Stable
class BottomNavigationState {
    var selectedIndex by mutableIntStateOf(0)
    private var selectionHandler: (Int) -> Unit = {}

    fun select(index: Int) {
        selectedIndex = index
        selectionHandler(index)
    }

    fun setSelectionHandler(handler: (Int) -> Unit) {
        selectionHandler = handler
    }
}

@Composable
fun AdaptiveNavigationBar(
    modifier: Modifier = Modifier,
    isTablet: Boolean,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val (colorPalette, typography) = LocalAppearance.current

    val gradient = remember(colorPalette) {
        val dynamicNearBlack = when {
            colorPalette === PureBlackColorPalette -> {
                lerp(Color.Black, colorPalette.accent, 0.08f)
            }
            colorPalette.isDark -> {
                val tintedBase = lerp(colorPalette.background0, colorPalette.accent, 0.20f)
                lerp(Color.Black, tintedBase, 0.42f)
            }
            else -> {
                lerp(colorPalette.background0, colorPalette.accent, 0.10f)
            }
        }

        val bottomEdgeColor = if (colorPalette.isDark) {
            lerp(colorPalette.background1, dynamicNearBlack, 0.60f)
        } else {
            dynamicNearBlack
        }

        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.22f to dynamicNearBlack.copy(alpha = 0.35f),
                0.42f to dynamicNearBlack.copy(alpha = 0.78f),
                0.62f to dynamicNearBlack.copy(alpha = 0.96f),
                1.00f to bottomEdgeColor
            )
        )
    }

    val bottomInset = WindowInsets.systemBars
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(gradient)
    ) {
        // Dedicated top fade extension layer extending higher into the content above the bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BottomNavigationBarHeight)
                .selectableGroup()
                .padding(horizontal = if (isTablet) 12.dp else 0.dp),
            horizontalArrangement = if (isTablet) {
                Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
            } else {
                Arrangement.spacedBy(0.dp)
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavigationItems.forEach { item ->
                val isSelected = selectedIndex == item.index
                val interactionSource = remember(item.index) { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val iconScale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.90f
                        isSelected -> 1.08f
                        else -> 1f
                    },
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = 420f
                    ),
                    label = "ShortNavigationIconScale_${item.index}"
                )

                ShortNavigationBarItem(
                    modifier = if (isTablet) {
                        Modifier
                            .widthIn(min = 112.dp, max = 164.dp)
                            .fillMaxHeight()
                    } else {
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    },
                    selected = isSelected,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onItemSelected(item.index)
                    },
                    interactionSource = interactionSource,
                    iconPosition = if (isTablet) {
                        NavigationItemIconPosition.Start
                    } else {
                        NavigationItemIconPosition.Top
                    },
                    icon = {
                        Icon(
                            painter = painterResource(item.icon),
                            contentDescription = item.label,
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                        )
                    },
                    label = {
                        Text(
                            text = item.label,
                            style = (if (isSelected) typography.xxs.semiBold else typography.xxs.medium)
                                .color(
                                    if (isSelected) colorPalette.text else colorPalette.textSecondary
                                )
                                .center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = ShortNavigationBarItemDefaults.colors(
                        selectedIconColor = colorPalette.accent,
                        selectedTextColorTopIconPosition = colorPalette.text,
                        selectedTextColorStartIconPosition = colorPalette.accent,
                        selectedIndicatorColor = colorPalette.accent.copy(
                            alpha = if (colorPalette.isDark) 0.28f else 0.16f
                        ),
                        unselectedIconColor = colorPalette.textSecondary,
                        unselectedTextColor = colorPalette.textSecondary
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bottomInset)
        )
    }
}

private data class BottomNavigationItemData(
    val index: Int,
    val label: String,
    val icon: Int
)