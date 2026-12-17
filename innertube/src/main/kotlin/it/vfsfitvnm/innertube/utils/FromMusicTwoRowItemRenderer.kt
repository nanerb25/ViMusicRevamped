package it.vfsfitvnm.innertube.utils

import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.MusicTwoRowItemRenderer
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.models.Runs
import it.vfsfitvnm.innertube.models.highestQuality

fun Innertube.AlbumItem.Companion.from(renderer: MusicTwoRowItemRenderer): Innertube.AlbumItem? {
    val subtitleRuns = renderer.subtitle?.runs.orEmpty()
    val authorRuns = subtitleRuns.filter { it.navigationEndpoint?.browseEndpoint != null }
    val yearRun = subtitleRuns.lastOrNull()?.text?.trim()?.takeIf { it.length == 4 && it.toIntOrNull() != null }

    val browseEndpoint = renderer.title?.runs?.firstOrNull()?.navigationEndpoint?.browseEndpoint
        ?: renderer.navigationEndpoint?.browseEndpoint

    return Innertube.AlbumItem(
        info = Innertube.Info(
            name = renderer.title?.runs?.firstOrNull()?.text,
            endpoint = browseEndpoint
        ),
        authors = authorRuns
            .map<Runs.Run, Innertube.Info<NavigationEndpoint.Endpoint.Browse>>(Innertube::Info)
            .distinctBy { it.name?.lowercase() }
            .takeIf { it.isNotEmpty() },
        year = yearRun,
        thumbnail = renderer
            .thumbnailRenderer
            ?.musicThumbnailRenderer
            ?.thumbnail
            ?.thumbnails
            ?.highestQuality()
    ).takeIf { it.info?.endpoint?.browseId != null }
}

fun Innertube.ArtistItem.Companion.from(renderer: MusicTwoRowItemRenderer): Innertube.ArtistItem? {
    val browseEndpoint = renderer.title?.runs?.firstOrNull()?.navigationEndpoint?.browseEndpoint
        ?: renderer.navigationEndpoint?.browseEndpoint

    return Innertube.ArtistItem(
        info = Innertube.Info(
            name = renderer.title?.runs?.firstOrNull()?.text,
            endpoint = browseEndpoint
        ),
        subscribersCountText = renderer
            .subtitle
            ?.runs
            ?.firstOrNull()
            ?.text,
        thumbnail = renderer
            .thumbnailRenderer
            ?.musicThumbnailRenderer
            ?.thumbnail
            ?.thumbnails
            ?.highestQuality()
    ).takeIf { it.info?.endpoint?.browseId != null }
}

fun Innertube.PlaylistItem.Companion.from(renderer: MusicTwoRowItemRenderer): Innertube.PlaylistItem? {
    val subtitleRuns = renderer.subtitle?.runs.orEmpty()
    val channelRun = subtitleRuns.firstOrNull { run ->
        val text = run.text?.trim()
        !text.isNullOrEmpty() &&
                text != "•" &&
                text != "·" &&
                !text.equals("Playlist", ignoreCase = true) &&
                !text.equals("Mix", ignoreCase = true) &&
                !text.contains("songs", ignoreCase = true) &&
                !text.contains("tracks", ignoreCase = true)
    } ?: subtitleRuns.getOrNull(2) ?: subtitleRuns.firstOrNull()

    val songCount = subtitleRuns.firstNotNullOfOrNull { run ->
        run.text?.split(' ')?.firstOrNull()?.toIntOrNull()
    }

    val browseEndpoint = renderer.title?.runs?.firstOrNull()?.navigationEndpoint?.browseEndpoint
        ?: renderer.navigationEndpoint?.browseEndpoint

    return Innertube.PlaylistItem(
        info = Innertube.Info(
            name = renderer.title?.runs?.firstOrNull()?.text,
            endpoint = browseEndpoint
        ),
        channel = channelRun?.let(Innertube::Info),
        songCount = songCount,
        thumbnail = renderer
            .thumbnailRenderer
            ?.musicThumbnailRenderer
            ?.thumbnail
            ?.thumbnails
            ?.highestQuality()
    ).takeIf { it.info?.endpoint?.browseId != null }
}
