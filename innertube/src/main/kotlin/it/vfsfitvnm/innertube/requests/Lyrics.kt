package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.BrowseResponse
import it.vfsfitvnm.innertube.models.NextResponse
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.models.bodies.NextBody
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable

suspend fun Innertube.lyrics(videoId: String): Result<String?>? = runCatchingNonCancellable {
    val nextBody = NextBody(videoId = videoId)
    val nextContext = nextBody.context.withVisitorData()
    val nextResponse = client.post(NEXT) {
        setBody(nextBody.copy(context = nextContext))
        applyContext(nextContext)
        mask("contents.singleColumnMusicWatchNextResultsRenderer.tabbedRenderer.watchNextTabbedResultsRenderer.tabs.tabRenderer(endpoint,title)")
    }.body<NextResponse>()

    val tabs = nextResponse
        .contents
        ?.singleColumnMusicWatchNextResultsRenderer
        ?.tabbedRenderer
        ?.watchNextTabbedResultsRenderer
        ?.tabs
        .orEmpty()

    val lyricsTab = tabs.firstOrNull { tab ->
        val renderer = tab.tabRenderer
        renderer?.title.equals("Lyrics", ignoreCase = true) ||
            renderer?.endpoint?.browseEndpoint?.browseId?.startsWith("MPLY") == true
    } ?: tabs.getOrNull(1)

    val browseId = lyricsTab
        ?.tabRenderer
        ?.endpoint
        ?.browseEndpoint
        ?.browseId
        ?: return@runCatchingNonCancellable null

    val browseBody = BrowseBody(browseId = browseId)
    val browseContext = browseBody.context.withVisitorData()
    val response = client.post(BROWSE) {
        setBody(browseBody.copy(context = browseContext))
        applyContext(browseContext)
        mask("contents.sectionListRenderer.contents.musicDescriptionShelfRenderer.description")
    }.body<BrowseResponse>()

    response.contents
        ?.sectionListRenderer
        ?.contents
        ?.firstNotNullOfOrNull { it.musicDescriptionShelfRenderer?.description?.text }
}
