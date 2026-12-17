package com.nanerbs25.vimusicrevamped.ui.screens

import android.annotation.SuppressLint
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.nanerbs25.vimusicrevamped.enums.BuiltInPlaylist
import com.nanerbs25.vimusicrevamped.ui.screens.album.AlbumScreen
import com.nanerbs25.vimusicrevamped.ui.screens.artist.ArtistScreen
import com.nanerbs25.vimusicrevamped.ui.screens.builtinplaylist.BuiltInPlaylistScreen
import com.nanerbs25.vimusicrevamped.ui.screens.localplaylist.LocalPlaylistScreen
import com.nanerbs25.vimusicrevamped.ui.screens.mood.MoodScreen
import com.nanerbs25.vimusicrevamped.ui.screens.mood.MoreAlbumsScreen
import com.nanerbs25.vimusicrevamped.ui.screens.mood.MoreMoodsScreen
import com.nanerbs25.vimusicrevamped.ui.screens.playlist.PlaylistScreen
import com.nanerbs25.vimusicrevamped.ui.screens.settings.SettingsScreen
import it.vfsfitvnm.compose.routing.Route0
import it.vfsfitvnm.compose.routing.Route1
import it.vfsfitvnm.compose.routing.Route2
import it.vfsfitvnm.compose.routing.RouteHandlerScope

val albumRoute = Route1<String?>("albumRoute")
val artistRoute = Route1<String?>("artistRoute")
val builtInPlaylistRoute = Route1<BuiltInPlaylist>("builtInPlaylistRoute")
val localPlaylistRoute = Route1<Long?>("localPlaylistRoute")
val playlistRoute = Route1<String?>("playlistRoute")
val searchResultRoute = Route1<String>("searchResultRoute")
val settingsRoute = Route0("settingsRoute")
val moodRoute = Route2<String?, String?>("moodRoute")
val discoverMoodsRoute = Route0("discoverMoodsRoute")
val discoverNewReleasesRoute = Route0("discoverNewReleasesRoute")

@Composable
private fun RouteHandlerScope.RequireArg(
    value: String?,
    content: @Composable (String) -> Unit
) {
    val validValue = value?.takeIf(String::isNotBlank)
    if (validValue != null) {
        content(validValue)
    } else {
        LaunchedEffect(Unit) { pop() }
    }
}

@SuppressLint("ComposableNaming")
@OptIn(ExperimentalAnimationApi::class, ExperimentalFoundationApi::class)
@Composable
fun RouteHandlerScope.globalRoutes() {
    albumRoute { browseId ->
        RequireArg(browseId) { id ->
            AlbumScreen(
                browseId = id,
                onBack = pop
            )
        }
    }

    artistRoute { browseId ->
        RequireArg(browseId) { id ->
            ArtistScreen(
                browseId = id,
                onBack = pop
            )
        }
    }

    playlistRoute { browseId ->
        RequireArg(browseId) { id ->
            PlaylistScreen(
                browseId = id,
                onBack = pop
            )
        }
    }

    localPlaylistRoute { playlistId ->
        if (playlistId != null) {
            LocalPlaylistScreen(
                playlistId = playlistId,
                onBack = pop
            )
        } else {
            LaunchedEffect(Unit) { pop() }
        }
    }

    builtInPlaylistRoute { builtInPlaylist ->
        BuiltInPlaylistScreen(
            builtInPlaylist = builtInPlaylist,
            onBack = pop
        )
    }

    moodRoute { browseId, params ->
        RequireArg(browseId) { id ->
            MoodScreen(
                browseId = id,
                params = params,
                onBack = pop
            )
        }
    }

    settingsRoute {
        SettingsScreen(
            onBack = pop
        )
    }

    discoverMoodsRoute {
        MoreMoodsScreen(
            onBack = pop,
            onMoodClick = { mood ->
                mood.endpoint.browseId?.takeIf(String::isNotBlank)?.let { id ->
                    moodRoute.global(id, mood.endpoint.params)
                }
            }
        )
    }

    discoverNewReleasesRoute {
        MoreAlbumsScreen(
            onBack = pop,
            onAlbumClick = albumRoute::global
        )
    }
}
