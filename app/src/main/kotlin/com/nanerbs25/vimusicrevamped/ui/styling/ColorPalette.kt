package com.nanerbs25.vimusicrevamped.ui.styling

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.quantize.QuantizerCelebi
import com.materialkolor.scheme.SchemeExpressive
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.score.Score
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteMode
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteName

private val MochaDarkBase0 = Color(0xFF1B1614)
private val MochaDarkBase1 = Color(0xFF26201D)
private val MochaDarkBase2 = Color(0xFF332B27)
private val MochaDarkText = Color(0xFFF4EFEA)
private val MochaDarkTextSecondary = Color(0xFFC5BCB3)
private val MochaDarkTextDisabled = Color(0xFF8B827A)
private val MochaAccentDark = Color(0xFFD4A373)

private val MochaLightBase0 = Color(0xFFFCF8F4)
private val MochaLightBase1 = Color(0xFFF3ECE1)
private val MochaLightBase2 = Color(0xFFE8DFD1)
private val MochaLightText = Color(0xFF2A231E)
private val MochaLightTextSecondary = Color(0xFF6E6359)
private val MochaLightTextDisabled = Color(0xFFA39A90)
private val MochaAccentLight = Color(0xFF8C6239)

private const val NEUTRAL_FALLBACK_DARK = 0xFF7A736E.toInt()
private const val NEUTRAL_FALLBACK_LIGHT = 0xFF9C948E.toInt()
private const val LOW_CHROMA_THRESHOLD = 12.0

@Immutable
data class ColorPalette(
    val background0: Color,
    val background1: Color,
    val background2: Color,
    val accent: Color,
    val onAccent: Color,
    val red: Color = Color(0xFFE24C4B),
    val blue: Color = Color(0xFF4C8BF5),
    val text: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val isDark: Boolean,
    val artworkColor: Color? = null,
    val secondaryAccent: Color = accent,
    val tertiaryAccent: Color = accent,
    val artworkColors: List<Color> = emptyList()
) {
    companion object : Saver<ColorPalette, List<Any>> {
        override fun restore(value: List<Any>) = when (val accent = value[0] as Int) {
            0 -> DefaultDarkColorPalette
            1 -> DefaultLightColorPalette
            2 -> PureBlackColorPalette
            else -> dynamicColorPaletteOf(
                seedColor = accent,
                isDark = value[1] as Boolean
            )
        }

        override fun SaverScope.save(value: ColorPalette) =
            listOf(
                when {
                    value === DefaultDarkColorPalette -> 0
                    value === DefaultLightColorPalette -> 1
                    value === PureBlackColorPalette -> 2
                    else -> value.accent.toArgb()
                },
                value.isDark
            )
    }
}

// Mocha signature dark palette
val DefaultDarkColorPalette = ColorPalette(
    background0 = MochaDarkBase0,
    background1 = MochaDarkBase1,
    background2 = MochaDarkBase2,
    text = MochaDarkText,
    textSecondary = MochaDarkTextSecondary,
    textDisabled = MochaDarkTextDisabled,
    accent = MochaAccentDark,
    onAccent = Color(0xFF1B1614),
    isDark = true
)

// Mocha signature light palette
val DefaultLightColorPalette = ColorPalette(
    background0 = MochaLightBase0,
    background1 = MochaLightBase1,
    background2 = MochaLightBase2,
    text = MochaLightText,
    textSecondary = MochaLightTextSecondary,
    textDisabled = MochaLightTextDisabled,
    accent = MochaAccentLight,
    onAccent = Color.White,
    isDark = false
)

// AMOLED Pure Black with Mocha accent
val PureBlackColorPalette = DefaultDarkColorPalette.copy(
    background0 = Color.Black,
    background1 = Color.Black,
    background2 = Color(0xFF1B1614)
)

fun colorPaletteOf(
    colorPaletteName: ColorPaletteName,
    colorPaletteMode: ColorPaletteMode,
    isSystemInDarkMode: Boolean
): ColorPalette {
    val isDark = when (colorPaletteMode) {
        ColorPaletteMode.Light -> false
        ColorPaletteMode.Dark -> true
        ColorPaletteMode.System -> isSystemInDarkMode
    }
    return when (colorPaletteName) {
        ColorPaletteName.Default -> if (isDark) DefaultDarkColorPalette else DefaultLightColorPalette
        ColorPaletteName.Dynamic -> dynamicColorPaletteOf(
            seedColor = if (isDark) MochaAccentDark.toArgb() else MochaAccentLight.toArgb(),
            isDark = isDark,
            useExpressive = true
        )
        ColorPaletteName.PureBlack -> PureBlackColorPalette
    }
}

private fun tuneArtworkColor(argb: Int, isDark: Boolean): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(argb, hsl)
    if (isDark) {
        hsl[1] = hsl[1].coerceAtMost(0.62f)
        hsl[2] = hsl[2].coerceIn(0.22f, 0.42f)
    } else {
        hsl[1] = hsl[1].coerceAtMost(0.55f)
        hsl[2] = hsl[2].coerceIn(0.80f, 0.94f)
    }
    return Color(ColorUtils.HSLToColor(hsl))
}

fun extractArtworkColors(
    bitmap: Bitmap,
    isDark: Boolean,
    fallbackColor: Color,
    maxColors: Int = 4
): List<Color> {
    return runCatching {
        val softwareBitmap =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return listOf(fallbackColor)
            } else {
                bitmap
            }
        val scaled = softwareBitmap.scaleForMonet(maxDimension = 64)
        try {
            val palette = Palette.from(scaled)
                .maximumColorCount(24)
                .generate()

            val orderedSwatches = if (isDark) {
                listOfNotNull(
                    palette.vibrantSwatch,
                    palette.darkVibrantSwatch,
                    palette.lightVibrantSwatch,
                    palette.mutedSwatch,
                    palette.darkMutedSwatch,
                    palette.lightMutedSwatch,
                    palette.dominantSwatch
                )
            } else {
                listOfNotNull(
                    palette.lightVibrantSwatch,
                    palette.vibrantSwatch,
                    palette.lightMutedSwatch,
                    palette.mutedSwatch,
                    palette.darkVibrantSwatch,
                    palette.darkMutedSwatch,
                    palette.dominantSwatch
                )
            }

            val distinctArgbs = buildList {
                for (swatch in orderedSwatches) {
                    if (swatch.rgb !in this) add(swatch.rgb)
                }
                for (swatch in palette.swatches.sortedByDescending { it.population }) {
                    if (swatch.rgb !in this) add(swatch.rgb)
                }
            }

            distinctArgbs
                .take(maxColors)
                .map { tuneArtworkColor(it, isDark) }
                .ifEmpty { listOf(fallbackColor) }
        } finally {
            if (scaled !== softwareBitmap) scaled.recycle()
            if (softwareBitmap !== bitmap) softwareBitmap.recycle()
        }
    }.getOrDefault(listOf(fallbackColor))
}

fun extractArtworkColor(
    bitmap: Bitmap,
    isDark: Boolean,
    fallbackColor: Color
): Color = extractArtworkColors(bitmap, isDark, fallbackColor, maxColors = 1).firstOrNull() ?: fallbackColor

fun dynamicColorPaletteOf(
    bitmap: Bitmap,
    isDark: Boolean,
    useExpressive: Boolean = true
): ColorPalette? {
    val softwareBitmap =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return null
        } else {
            bitmap
        }

    val scaled = softwareBitmap.scaleForMonet(maxDimension = 64)
    val pixels = IntArray(scaled.width * scaled.height)
    scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)

    if (scaled !== softwareBitmap) scaled.recycle()
    if (softwareBitmap !== bitmap) softwareBitmap.recycle()

    val quantized = QuantizerCelebi.quantize(pixels, 32)
    val fallbackArgb = if (isDark) NEUTRAL_FALLBACK_DARK else NEUTRAL_FALLBACK_LIGHT

    // Pass an explicit neutral fallback so mostly white/gray thumbnails never default to Google Blue
    val scoredColors = Score.score(quantized, 4, fallbackArgb, true)
    val seedColor = scoredColors.firstOrNull() ?: fallbackArgb
    val seedHct = Hct.fromInt(seedColor)

    // Avoid SchemeExpressive hue rotation on neutral/low-chroma thumbnails
    val effectiveExpressive = useExpressive && seedHct.chroma >= LOW_CHROMA_THRESHOLD

    val basePalette = dynamicColorPaletteOf(
        seedColor = seedColor,
        isDark = isDark,
        useExpressive = effectiveExpressive
    )

    val artworkTints = scoredColors
        .take(4)
        .map { tuneArtworkColor(it, isDark) }
        .ifEmpty { listOf(basePalette.background2) }

    return basePalette.copy(
        artworkColor = artworkTints.first(),
        artworkColors = artworkTints
    )
}

/**
 * Generates an expressive Material 3 Monet dynamic palette (Spec 2025).
 */
fun dynamicColorPaletteOf(
    seedColor: Int,
    isDark: Boolean,
    useExpressive: Boolean = true
): ColorPalette {
    val sourceHct = Hct.fromInt(seedColor)
    val scheme = if (useExpressive && sourceHct.chroma >= LOW_CHROMA_THRESHOLD) {
        SchemeExpressive(
            sourceColorHct = sourceHct,
            isDark = isDark,
            contrastLevel = 0.0,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
            platform = DynamicScheme.Platform.PHONE
        )
    } else {
        SchemeTonalSpot(
            sourceColorHct = sourceHct,
            isDark = isDark,
            contrastLevel = 0.0,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
            platform = DynamicScheme.Platform.PHONE
        )
    }

    val dynamicColors = MaterialDynamicColors()

    val monetSurface = Color(dynamicColors.surface.getArgb(scheme))
    val monetSurfaceLow = Color(dynamicColors.surfaceContainerLow.getArgb(scheme))
    val monetSurfaceHigh = Color(dynamicColors.surfaceContainerHigh.getArgb(scheme))
    val monetPrimary = Color(dynamicColors.primary.getArgb(scheme))
    val monetOnPrimary = Color(dynamicColors.onPrimary.getArgb(scheme))
    val monetSecondary = Color(dynamicColors.secondary.getArgb(scheme))
    val monetTertiary = Color(dynamicColors.tertiary.getArgb(scheme))
    val monetOnSurface = Color(dynamicColors.onSurface.getArgb(scheme))
    val monetOnSurfaceVariant = Color(dynamicColors.onSurfaceVariant.getArgb(scheme))
    val monetOutline = Color(dynamicColors.outline.getArgb(scheme))

    return if (isDark) {
        ColorPalette(
            background0 = lerp(MochaDarkBase0, monetSurface, 0.94f),
            background1 = lerp(MochaDarkBase1, monetSurfaceLow, 0.94f),
            background2 = lerp(MochaDarkBase2, monetSurfaceHigh, 0.94f),
            accent = monetPrimary,
            onAccent = monetOnPrimary,
            secondaryAccent = monetSecondary,
            tertiaryAccent = monetTertiary,
            text = lerp(MochaDarkText, monetOnSurface, 0.92f),
            textSecondary = lerp(MochaDarkTextSecondary, monetOnSurfaceVariant, 0.92f),
            textDisabled = lerp(MochaDarkTextDisabled, monetOutline, 0.92f),
            isDark = true
        )
    } else {
        ColorPalette(
            background0 = lerp(MochaLightBase0, monetSurface, 0.94f),
            background1 = lerp(MochaLightBase1, monetSurfaceLow, 0.94f),
            background2 = lerp(MochaLightBase2, monetSurfaceHigh, 0.94f),
            accent = monetPrimary,
            onAccent = monetOnPrimary,
            secondaryAccent = monetSecondary,
            tertiaryAccent = monetTertiary,
            text = lerp(MochaLightText, monetOnSurface, 0.92f),
            textSecondary = lerp(MochaLightTextSecondary, monetOnSurfaceVariant, 0.92f),
            textDisabled = lerp(MochaLightTextDisabled, monetOutline, 0.92f),
            isDark = false
        )
    }
}

fun ColorPalette.mochaArtworkTint(seedColor: Int): Color {
    if (this === PureBlackColorPalette) return Color.Black
    val tuned = tuneArtworkColor(seedColor, isDark)
    return lerp(background2, tuned, 0.88f)
}

@Deprecated(
    message = "Use dynamicColorPaletteOf(seedColor: Int, isDark: Boolean) for Monet HCT palettes",
    replaceWith = ReplaceWith("dynamicColorPaletteOf(ColorUtils.HSLToColor(hsl), isDark)")
)
fun dynamicColorPaletteOf(hsl: FloatArray, isDark: Boolean): ColorPalette =
    dynamicColorPaletteOf(seedColor = ColorUtils.HSLToColor(hsl), isDark = isDark)

private fun Bitmap.scaleForMonet(maxDimension: Int = 64): Bitmap {
    if (width <= maxDimension && height <= maxDimension) return this
    val scale = maxDimension.toFloat() / maxOf(width, height)
    val targetWidth = (width * scale).toInt().coerceAtLeast(1)
    val targetHeight = (height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(this, targetWidth, targetHeight, true)
}

inline val ColorPalette.surfaceContainer: Color
    get() = lerp(background1, background2, 0.5f)

inline val ColorPalette.surfaceContainerHighest: Color
    get() = when {
        this === PureBlackColorPalette -> Color(0xFF1F1F1F)
        isDark -> lerp(background2, Color.White, 0.06f)
        else -> lerp(background2, Color.Black, 0.05f)
    }

inline val ColorPalette.accentContainer: Color
    get() = if (isDark) {
        lerp(background2, accent, 0.28f)
    } else {
        lerp(background1, accent, 0.20f)
    }

inline val ColorPalette.onAccentContainer: Color
    get() = if (isDark) {
        lerp(text, accent, 0.35f)
    } else {
        lerp(text, accent, 0.45f)
    }

inline val ColorPalette.collapsedPlayerProgressBar: Color
    get() = if (this === DefaultDarkColorPalette || this === DefaultLightColorPalette || this === PureBlackColorPalette) {
        text
    } else {
        accent
    }

inline val ColorPalette.favoritesIcon: Color
    get() = accent

inline val ColorPalette.shimmer: Color
    get() = if (this === DefaultDarkColorPalette || this === DefaultLightColorPalette || this === PureBlackColorPalette) {
        Color(0xFF4C423B)
    } else {
        lerp(background2, accent, 0.25f)
    }

inline val ColorPalette.navigationRail: Color
    get() = when {
        this === PureBlackColorPalette -> Color(0xFF0E0E0E)
        isDark -> lerp(background0, background1, 0.75f)
        else -> lerp(background0, background1, 0.65f)
    }

inline val ColorPalette.primaryButton: Color
    get() = if (this === PureBlackColorPalette) {
        Color(0xFF1E1E1E)
    } else {
        background2
    }

inline val ColorPalette.overlay: Color
    get() = Color.Black.copy(alpha = 0.72f)

inline val ColorPalette.onOverlay: Color
    get() = Color.White

inline val ColorPalette.onOverlayShimmer: Color
    get() = Color(0xFF8B827A)

inline val ColorPalette.collapsedPlayerContainer: Color
    get() = when {
        this === PureBlackColorPalette -> Color(0xFF141414)
        artworkColor != null -> artworkColor
        else -> background2
    }

inline val ColorPalette.playerBackgroundTint: Color
    get() = when {
        this === PureBlackColorPalette -> Color.Black
        artworkColor != null -> artworkColor
        else -> background2
    }