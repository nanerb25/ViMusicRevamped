package it.vfsfitvnm.innertube.requests

import io.ktor.http.Url
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.models.bodies.BrowseBody

suspend fun Innertube.albumPage(browseBody: BrowseBody): Result<Innertube.PlaylistOrAlbumPage>? =
    albumPage(browseId = browseBody.browseId)

suspend fun Innertube.albumPage(browseId: String): Result<Innertube.PlaylistOrAlbumPage>? {
    return playlistPage(browseId = browseId)?.map { album ->
        album.url?.let { Url(it).parameters["list"] }?.let { playlistId ->
            playlistPage(browseId = "VL$playlistId")?.getOrNull()?.let { playlist ->
                album.copy(songsPage = playlist.songsPage)
            }
        } ?: album
    }?.map { album ->
        val albumInfo = Innertube.Info(
            name = album.title,
            endpoint = NavigationEndpoint.Endpoint.Browse(browseId = browseId)
        )

        album.copy(
            songsPage = album.songsPage?.copy(
                items = album.songsPage.items?.map { song ->
                    song.copy(
                        authors = song.authors ?: album.authors,
                        album = albumInfo,
                        thumbnail = album.thumbnail
                    )
                }
            )
        )
    }
}
