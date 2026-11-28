package com.nanerbs25.vimusicrevamped.ui.styling

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import com.nanerbs25.vimusicrevamped.enums.ThumbnailRoundness

data class Appearance(
    val colorPalette: ColorPalette,
    val typography: Typography,
    val thumbnailRoundness: ThumbnailRoundness,
) {
    val thumbnailShape: Shape
        get() = thumbnailRoundness.listShape()

    val playerThumbnailShape: Shape
        get() = thumbnailRoundness.shape()

    companion object : Saver<Appearance, List<Any>> {
        @Suppress("UNCHECKED_CAST")
        override fun restore(value: List<Any>): Appearance {
            val thumbnailRoundness = when (val storedShape = value[2]) {
                is String -> ThumbnailRoundness.valueOf(storedShape)
                is Int -> when (storedShape) {
                    2 -> ThumbnailRoundness.Light
                    4 -> ThumbnailRoundness.Medium
                    8 -> ThumbnailRoundness.Heavy
                    else -> ThumbnailRoundness.None
                }
                else -> ThumbnailRoundness.Default
            }
            return Appearance(
                colorPalette = ColorPalette.restore(value[0] as List<Any>),
                typography = Typography.restore(value[1] as List<Any>),
                thumbnailRoundness = thumbnailRoundness
            )
        }

        override fun SaverScope.save(value: Appearance) =
            listOf(
                with (ColorPalette.Companion) { save(value.colorPalette) },
                with (Typography.Companion) { save(value.typography) },
                value.thumbnailRoundness.name
            )
    }
}

val LocalAppearance = staticCompositionLocalOf<Appearance> { TODO() }
