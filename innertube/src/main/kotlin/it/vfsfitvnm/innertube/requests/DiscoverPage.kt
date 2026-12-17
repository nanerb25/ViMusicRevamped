package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.BrowseResponse
import it.vfsfitvnm.innertube.models.MusicCarouselShelfRenderer
import it.vfsfitvnm.innertube.models.MusicTwoRowItemRenderer
import it.vfsfitvnm.innertube.models.Runs
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.models.highestQuality
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.from
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable

suspend fun Innertube.discoverPage() = runCatchingNonCancellable {
    val body = BrowseBody(browseId = "FEmusic_explore")
    val requestContext = body.context.withVisitorData()
    val response = client.post(BROWSE) {
        setBody(body.copy(context = requestContext))
        applyContext(requestContext)
        mask("contents")
    }.body<BrowseResponse>()

    val sections = response
        .contents
        ?.singleColumnBrowseResultsRenderer
        ?.tabs
        ?.firstOrNull()
        ?.tabRenderer
        ?.content
        ?.sectionListRenderer
        ?.contents
        .orEmpty()

    val newReleaseShelf = sections.find {
        it.musicCarouselShelfRenderer
            ?.header
            ?.musicCarouselShelfBasicHeaderRenderer
            ?.moreContentButton
            ?.buttonRenderer
            ?.navigationEndpoint
            ?.browseEndpoint
            ?.browseId == "FEmusic_new_releases_albums"
    }?.musicCarouselShelfRenderer

    val moodsShelf = sections.find {
        it.musicCarouselShelfRenderer
            ?.header
            ?.musicCarouselShelfBasicHeaderRenderer
            ?.moreContentButton
            ?.buttonRenderer
            ?.navigationEndpoint
            ?.browseEndpoint
            ?.browseId == "FEmusic_moods_and_genres"
    }?.musicCarouselShelfRenderer

    val trendingShelf = sections.find {
        it.musicCarouselShelfRenderer
            ?.header
            ?.musicCarouselShelfBasicHeaderRenderer
            ?.moreContentButton
            ?.buttonRenderer
            ?.navigationEndpoint
            ?.browseEndpoint
            ?.browseEndpointContextSupportedConfigs
            ?.browseEndpointContextMusicConfig
            ?.pageType == "MUSIC_PAGE_TYPE_PLAYLIST"
    }?.musicCarouselShelfRenderer

    Innertube.DiscoverPage(
        newReleaseAlbums = newReleaseShelf
            ?.contents
            ?.mapNotNull { it.musicTwoRowItemRenderer?.toAlbumItem() }
            .orEmpty(),
        moods = moodsShelf
            ?.contents
            ?.mapNotNull { it.musicNavigationButtonRenderer?.toMood() }
            .orEmpty(),
        trending = Innertube.DiscoverPage.Trending(
            songs = trendingShelf
                ?.contents
                ?.mapNotNull(MusicCarouselShelfRenderer.Content::musicResponsiveListItemRenderer)
                ?.mapNotNull(Innertube.SongItem::from)
                .orEmpty(),
            endpoint = trendingShelf
                ?.header
                ?.musicCarouselShelfBasicHeaderRenderer
                ?.moreContentButton
                ?.buttonRenderer
                ?.navigationEndpoint
                ?.browseEndpoint
        )
    )
}

fun MusicTwoRowItemRenderer.toAlbumItem(): Innertube.AlbumItem? {
    val subtitleRuns = subtitle?.runs.orEmpty()
    val authorRuns = subtitleRuns.filter { it.navigationEndpoint?.browseEndpoint != null }
    val yearRun = subtitleRuns.lastOrNull()?.text?.trim()?.takeIf { it.length == 4 && it.toIntOrNull() != null }

    return Innertube.AlbumItem(
        info = Innertube.Info(
            name = title?.text,
            endpoint = navigationEndpoint?.browseEndpoint
        ),
        authors = authorRuns
            .map<Runs.Run, Innertube.Info<NavigationEndpoint.Endpoint.Browse>>(Innertube::Info)
            .distinctBy { it.name?.lowercase() }
            .takeIf { it.isNotEmpty() },
        year = yearRun,
        thumbnail = thumbnailRenderer?.musicThumbnailRenderer?.thumbnail?.thumbnails?.highestQuality()
    ).takeIf { it.info?.endpoint?.browseId != null }
}
