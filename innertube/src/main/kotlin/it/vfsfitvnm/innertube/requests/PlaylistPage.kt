package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.BrowseResponse
import it.vfsfitvnm.innertube.models.ContinuationResponse
import it.vfsfitvnm.innertube.models.MusicCarouselShelfRenderer
import it.vfsfitvnm.innertube.models.MusicShelfRenderer
import it.vfsfitvnm.innertube.models.highestQuality
import it.vfsfitvnm.innertube.models.Context
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.models.bodies.ContinuationBody
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.from
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable

suspend fun Innertube.playlistPage(browseBody: BrowseBody) =
    playlistPage(browseId = browseBody.browseId, params = browseBody.params, context = browseBody.context)

suspend fun Innertube.playlistPage(continuationBody: ContinuationBody) =
    playlistPageContinuation(continuationBody = continuationBody)

suspend fun Innertube.playlistPage(
    browseId: String,
    params: String? = null,
    context: Context = BrowseBody(browseId = browseId, params = params).context
) = runCatchingNonCancellable {
    val body = BrowseBody(
        browseId = browseId,
        params = params,
        context = context
    )
    val requestContext = body.context.withVisitorData()
    val response = client.post(BROWSE) {
        setBody(body.copy(context = requestContext))
        applyContext(requestContext)
    }.body<BrowseResponse>()

    val header = response
        .contents
        ?.twoColumnBrowseResultsRenderer
        ?.tabs
        ?.firstOrNull()
        ?.tabRenderer
        ?.content
        ?.sectionListRenderer
        ?.contents
        ?.firstOrNull()
        ?.musicResponsiveHeaderRenderer

    val contents = response
        .contents
        ?.twoColumnBrowseResultsRenderer
        ?.secondaryContents
        ?.sectionListRenderer
        ?.contents

    val musicShelfRenderer = contents
        ?.firstOrNull()
        ?.musicShelfRenderer

    val otherVersionsSection = if (contents?.size == 3) contents.getOrNull(1)
    else {
        val section = contents?.getOrNull(1)
        if (section?.musicCarouselShelfRenderer?.contents?.size == 10) null
        else section
    }

    val relatedAlbumsSection = if (contents?.size == 3) contents.getOrNull(2)
    else {
        val section = contents?.getOrNull(1)
        if (section?.musicCarouselShelfRenderer?.contents?.size == 10) section
        else null
    }

    Innertube.PlaylistOrAlbumPage(
        title = header
            ?.title
            ?.text,
        thumbnail = header
            ?.thumbnail
            ?.musicThumbnailRenderer
            ?.thumbnail
            ?.thumbnails
            ?.highestQuality(),
        authors = header
            ?.straplineTextOne
            ?.splitBySeparator()
            ?.getOrNull(0)
            ?.map(Innertube::Info),
        year = header
            ?.subtitle
            ?.splitBySeparator()
            ?.getOrNull(1)
            ?.firstOrNull()
            ?.text,
        url = response
            .microformat
            ?.microformatDataRenderer
            ?.urlCanonical,
        songsPage = musicShelfRenderer
            ?.toSongsPage(),
        otherVersions = otherVersionsSection
            ?.musicCarouselShelfRenderer
            ?.contents
            ?.mapNotNull(MusicCarouselShelfRenderer.Content::musicTwoRowItemRenderer)
            ?.mapNotNull(Innertube.AlbumItem::from),
        relatedAlbums = relatedAlbumsSection
            ?.musicCarouselShelfRenderer
            ?.contents
            ?.mapNotNull(MusicCarouselShelfRenderer.Content::musicTwoRowItemRenderer)
            ?.mapNotNull(Innertube.AlbumItem::from)
    )
}

suspend fun Innertube.playlistPageContinuation(continuationBody: ContinuationBody) = runCatchingNonCancellable {
    val requestContext = continuationBody.context.withVisitorData()
    val response = client.post(BROWSE) {
        setBody(continuationBody.copy(context = requestContext))
        applyContext(requestContext)
        mask("continuationContents.musicPlaylistShelfContinuation(continuations,contents.$MUSIC_RESPONSIVE_LIST_ITEM_RENDERER_MASK)")
    }.body<ContinuationResponse>()

    response
        .continuationContents
        ?.musicShelfContinuation
        ?.toSongsPage()
}

suspend fun Innertube.playlistPageContinuation(continuation: String) =
    playlistPageContinuation(ContinuationBody(continuation = continuation))

private fun MusicShelfRenderer?.toSongsPage() =
    Innertube.ItemsPage(
        items = this
            ?.contents
            ?.mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
            ?.mapNotNull(Innertube.SongItem::from),
        continuation = this
            ?.continuations
            ?.firstOrNull()
            ?.nextContinuationData
            ?.continuation
    )
