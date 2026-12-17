package com.nanerbs25.vimusicrevamped.ui.styling

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Suppress("ClassName")
object Dimensions {
    // Consistent spacing scale shared by collection, detail, and settings screens.
    val screenHorizontalPadding = 16.dp
    val pageHorizontalPadding = 20.dp
    val sectionTopSpacing = 24.dp
    val sectionBottomSpacing = 10.dp
    val sectionContentSpacing = 12.dp
    val collectionGridHorizontalPadding = 10.dp
    val itemInfoSpacing = 6.dp
    val itemsVerticalPadding = 8.dp
    val touchTarget = 48.dp

    val navigationRailWidth = 72.dp
    val navigationRailWidthLandscape = 80.dp

    // Spotify + Material 3 Expressive component tokens
    val cardCornerRadius = 8.dp
    val sheetCornerRadius = 28.dp

    val headerHeight = 64.dp
    val headerContentPadding = 64.dp

    object thumbnails {
        val album = 128.dp
        val artist = 192.dp
        val song = 54.dp
        val playlist = album

        object player {
            val song: Dp
                @Composable
                get() {
                    val containerSize = LocalWindowInfo.current.containerSize
                    return with(LocalDensity.current) {
                        minOf(containerSize.width, containerSize.height).toDp()
                    }
                }
        }
    }

    val collapsedPlayer = 64.dp
}

inline val Dp.px: Int
    @Composable
    inline get() = with(LocalDensity.current) { roundToPx() }