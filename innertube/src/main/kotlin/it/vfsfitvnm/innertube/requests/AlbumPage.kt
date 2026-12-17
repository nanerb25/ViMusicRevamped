package it.vfsfitvnm.innertube.requests

import io.ktor.http.Url
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.models.bodies.BrowseBody

suspend fun Innertube.albumPage(browseBody: BrowseBody): Result<Innertube.PlaylistOrAlbumPage>? =
    albumPage(browseId = browseBody.browseId)

suspend fun Innertube.albumPage(browseId: String): Result<Innertube.PlaylistOrAlbumPage>? {
    return playlistPage(browseId = browseId)?.map { album ->
        val listId = album.url?.let { runCatching { Url(it).parameters["list"] }.getOrNull() }
        val basePage = if (!listId.isNullOrBlank()) {
            playlistPage(browseId = "VL$listId")?.getOrNull()?.let { playlist ->
                if (!playlist.songsPage?.items.isNullOrEmpty()) {
                    album.copy(songsPage = playlist.songsPage)
                } else {
                    album
                }
            } ?: album
        } else {
            album
        }

        val fullSongsPage = if (basePage.songsPage?.continuation != null) {
            fetchAllPlaylistSongs(basePage)
        } else {
            basePage.songsPage
        }

        val albumInfo = Innertube.Info(
            name = basePage.title,
            endpoint = NavigationEndpoint.Endpoint.Browse(browseId = browseId)
        )

        basePage.copy(
            songsPage = fullSongsPage?.copy(
                items = fullSongsPage.items?.map { song ->
                    song.copy(
                        authors = song.authors ?: basePage.authors,
                        album = song.album ?: albumInfo,
                        thumbnail = basePage.thumbnail ?: song.thumbnail
                    )
                }
            )
        )
    }
}
