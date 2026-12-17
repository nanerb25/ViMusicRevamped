package com.nanerbs25.vimusicrevamped.ui.styling

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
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

    val cardShape: Shape
        get() = RoundedCornerShape(Dimensions.cardCornerRadius)

    val pillShape: Shape
        get() = CircleShape

    val materialShapes: Shapes
        get() = Shapes(
            extraSmall = RoundedCornerShape(6.dp),
            small = RoundedCornerShape(Dimensions.cardCornerRadius),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(Dimensions.sheetCornerRadius)
        )

    val materialTypography: androidx.compose.material3.Typography
        get() = typography.toMaterialTypography()

    val materialColorScheme: ColorScheme
        get() = if (colorPalette.isDark) {
            darkColorScheme(
                primary = colorPalette.accent,
                onPrimary = colorPalette.onAccent,
                primaryContainer = colorPalette.accentContainer,
                onPrimaryContainer = colorPalette.onAccentContainer,
                secondary = colorPalette.accent,
                onSecondary = colorPalette.onAccent,
                secondaryContainer = colorPalette.background2,
                onSecondaryContainer = colorPalette.text,
                tertiary = colorPalette.blue,
                onTertiary = colorPalette.onAccent,
                background = colorPalette.background0,
                onBackground = colorPalette.text,
                surface = colorPalette.background0,
                onSurface = colorPalette.text,
                surfaceVariant = colorPalette.background2,
                onSurfaceVariant = colorPalette.textSecondary,
                surfaceContainerLowest = colorPalette.background0,
                surfaceContainerLow = colorPalette.background1,
                surfaceContainer = colorPalette.surfaceContainer,
                surfaceContainerHigh = colorPalette.background2,
                surfaceContainerHighest = colorPalette.surfaceContainerHighest,
                outline = colorPalette.textDisabled,
                outlineVariant = colorPalette.textDisabled.copy(alpha = 0.28f),
                error = colorPalette.red,
                onError = colorPalette.onAccent
            )
        } else {
            lightColorScheme(
                primary = colorPalette.accent,
                onPrimary = colorPalette.onAccent,
                primaryContainer = colorPalette.accentContainer,
                onPrimaryContainer = colorPalette.onAccentContainer,
                secondary = colorPalette.accent,
                onSecondary = colorPalette.onAccent,
                secondaryContainer = colorPalette.background2,
                onSecondaryContainer = colorPalette.text,
                tertiary = colorPalette.blue,
                onTertiary = colorPalette.onAccent,
                background = colorPalette.background0,
                onBackground = colorPalette.text,
                surface = colorPalette.background0,
                onSurface = colorPalette.text,
                surfaceVariant = colorPalette.background2,
                onSurfaceVariant = colorPalette.textSecondary,
                surfaceContainerLowest = colorPalette.background0,
                surfaceContainerLow = colorPalette.background1,
                surfaceContainer = colorPalette.surfaceContainer,
                surfaceContainerHigh = colorPalette.background2,
                surfaceContainerHighest = colorPalette.surfaceContainerHighest,
                outline = colorPalette.textDisabled,
                outlineVariant = colorPalette.textDisabled.copy(alpha = 0.28f),
                error = colorPalette.red,
                onError = colorPalette.onAccent
            )
        }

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
                else -> ThumbnailRoundness.Heavy
            }
            return Appearance(
                colorPalette = ColorPalette.restore(value[0] as List<Any>),
                typography = Typography.restore(value[1] as List<Any>),
                thumbnailRoundness = thumbnailRoundness
            )
        }

        override fun SaverScope.save(value: Appearance) =
            listOf(
                with(ColorPalette.Companion) { save(value.colorPalette) },
                with(Typography.Companion) { save(value.typography) },
                value.thumbnailRoundness.name
            )
    }
}

val LocalAppearance = staticCompositionLocalOf<Appearance> { TODO() }