package com.nanerbs25.vimusicrevamped.ui.screens.builtinplaylist

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import it.vfsfitvnm.compose.persist.PersistMapCleanup
import com.nanerbs25.vimusicrevamped.enums.BuiltInPlaylist

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun BuiltInPlaylistScreen(
    builtInPlaylist: BuiltInPlaylist,
    onBack: () -> Unit = {}
) {
    PersistMapCleanup(tagPrefix = "${builtInPlaylist.name}/")

    BuiltInPlaylistSongs(
        builtInPlaylist = builtInPlaylist,
        onBack = onBack
    )
}
