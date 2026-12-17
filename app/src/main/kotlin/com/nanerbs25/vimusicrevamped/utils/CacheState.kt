package com.nanerbs25.vimusicrevamped.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.MediaItem
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.service.PrecacheService
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance

@Composable
fun rememberIsCached(mediaId: String): Boolean {
    val format by Database.format(mediaId).collectAsState(initial = null)
    return format != null
}

fun isCached(mediaId: String): Boolean {
    return false
}

@Composable
fun PlaylistDownloadIcon(
    songs: List<MediaItem>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    HeaderIconButton(
        icon = R.drawable.download,
        color = LocalAppearance.current.colorPalette.text,
        onClick = {
            songs.forEach { mediaItem ->
                PrecacheService.scheduleCache(context.applicationContext, mediaItem)
            }
        },
        modifier = modifier
    )
}
