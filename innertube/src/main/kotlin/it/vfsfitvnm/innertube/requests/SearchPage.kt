package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.ContinuationResponse
import it.vfsfitvnm.innertube.models.MusicShelfRenderer
import it.vfsfitvnm.innertube.models.SearchResponse
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.bodies.ContinuationBody
import it.vfsfitvnm.innertube.models.bodies.SearchBody
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable

suspend fun <T : Innertube.Item> Innertube.searchPage(
    searchBody: SearchBody,
    fromMusicShelfRendererContent: (MusicShelfRenderer.Content) -> T?
) = runCatchingNonCancellable {
    val requestContext = searchBody.context.withVisitorData()
    val response = client.post(SEARCH) {
        setBody(searchBody.copy(context = requestContext))
        applyContext(requestContext)
    }.body<SearchResponse>()

    val musicShelves = response
        .contents
        ?.tabbedSearchResultsRenderer
        ?.tabs
        ?.asSequence()
        ?.mapNotNull { it.tabRenderer?.content?.sectionListRenderer }
        ?.flatMap { it.contents.orEmpty().asSequence() }
        ?.mapNotNull { it.musicShelfRenderer }
        ?.toList()

    val allItems = musicShelves
        ?.flatMap { it.contents.orEmpty() }
        ?.mapNotNull(fromMusicShelfRendererContent)

    val lastContinuation = musicShelves
        ?.lastOrNull()
        ?.continuations
        ?.firstOrNull()
        ?.nextContinuationData
        ?.continuation

    Innertube.ItemsPage(
        items = allItems,
        continuation = lastContinuation
    )
}

suspend fun <T : Innertube.Item> Innertube.searchPage(
    continuationBody: ContinuationBody,
    fromMusicShelfRendererContent: (MusicShelfRenderer.Content) -> T?
) = runCatchingNonCancellable {
    val requestContext = continuationBody.context.withVisitorData()
    val response = client.post(SEARCH) {
        setBody(continuationBody.copy(context = requestContext))
        applyContext(requestContext)
        mask("continuationContents.musicShelfContinuation(continuations,contents.$MUSIC_RESPONSIVE_LIST_ITEM_RENDERER_MASK)")
    }.body<ContinuationResponse>()

    response
        .continuationContents
        ?.musicShelfContinuation
        ?.toItemsPage(fromMusicShelfRendererContent)
}

suspend fun <T : Innertube.Item> Innertube.searchPage(
    query: String,
    params: String,
    fromMusicShelfRendererContent: (MusicShelfRenderer.Content) -> T?
) = searchPage(
    searchBody = SearchBody(query = query, params = params),
    fromMusicShelfRendererContent = fromMusicShelfRendererContent
)

suspend fun <T : Innertube.Item> Innertube.searchPage(
    continuation: String,
    fromMusicShelfRendererContent: (MusicShelfRenderer.Content) -> T?
) = searchPage(
    continuationBody = ContinuationBody(continuation = continuation),
    fromMusicShelfRendererContent = fromMusicShelfRendererContent
)

private fun <T : Innertube.Item> MusicShelfRenderer?.toItemsPage(mapper: (MusicShelfRenderer.Content) -> T?) =
    Innertube.ItemsPage(
        items = this
            ?.contents
            ?.mapNotNull(mapper),
        continuation = this
            ?.continuations
            ?.firstOrNull()
            ?.nextContinuationData
            ?.continuation
    )
