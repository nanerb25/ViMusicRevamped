package com.nanerbs25.vimusicrevamped.ui.screens.localplaylist

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteMode
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteName
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.colorPaletteOf
import com.nanerbs25.vimusicrevamped.utils.colorPaletteModeKey
import com.nanerbs25.vimusicrevamped.utils.colorPaletteNameKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import it.vfsfitvnm.compose.persist.PersistMapCleanup

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun LocalPlaylistScreen(
    playlistId: Long,
    onBack: () -> Unit = {}
) {
    val colorPaletteName by rememberPreference(colorPaletteNameKey, ColorPaletteName.Dynamic)
    val colorPaletteMode by rememberPreference(colorPaletteModeKey, ColorPaletteMode.System)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val basePalette = remember(colorPaletteName, colorPaletteMode, isSystemInDarkTheme) {
        colorPaletteOf(colorPaletteName, colorPaletteMode, isSystemInDarkTheme)
    }
    val currentAppearance = LocalAppearance.current
    val isolatedAppearance = remember(basePalette, currentAppearance.thumbnailRoundness) {
        currentAppearance.copy(colorPalette = basePalette)
    }
    CompositionLocalProvider(LocalAppearance provides isolatedAppearance) {
        PersistMapCleanup(tagPrefix = "localPlaylist/$playlistId/")

        LocalPlaylistSongs(
            playlistId = playlistId,
            onDelete = onBack,
            onBack = onBack
        )
    }
}
