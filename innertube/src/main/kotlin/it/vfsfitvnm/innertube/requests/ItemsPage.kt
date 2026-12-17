package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.BrowseResponse
import it.vfsfitvnm.innertube.models.ContinuationResponse
import it.vfsfitvnm.innertube.models.GridRenderer
import it.vfsfitvnm.innertube.models.MusicResponsiveListItemRenderer
import it.vfsfitvnm.innertube.models.MusicShelfRenderer
import it.vfsfitvnm.innertube.models.MusicTwoRowItemRenderer
import it.vfsfitvnm.innertube.models.SectionListRenderer
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.models.bodies.ContinuationBody
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable

suspend fun <T : Innertube.Item> Innertube.itemsPage(
    browseBody: BrowseBody,
    fromMusicResponsiveListItemRenderer: (MusicResponsiveListItemRenderer) -> T? = { null },
    fromMusicTwoRowItemRenderer: (MusicTwoRowItemRenderer) -> T? = { null },
) = runCatchingNonCancellable {
    val requestContext = browseBody.context.withVisitorData()
    val response = client.post(BROWSE) {
        setBody(browseBody.copy(context = requestContext))
        applyContext(requestContext)
    }.body<BrowseResponse>()

    response.toItemsPage(fromMusicResponsiveListItemRenderer, fromMusicTwoRowItemRenderer)
}

suspend fun <T : Innertube.Item> Innertube.itemsPage(
    continuationBody: ContinuationBody,
    fromMusicResponsiveListItemRenderer: (MusicResponsiveListItemRenderer) -> T? = { null },
    fromMusicTwoRowItemRenderer: (MusicTwoRowItemRenderer) -> T? = { null },
) = itemsPageContinuation(continuationBody, fromMusicResponsiveListItemRenderer, fromMusicTwoRowItemRenderer)

suspend fun <T : Innertube.Item> Innertube.itemsPage(
    browseId: String,
    params: String?,
    fromMusicResponsiveListItemRenderer: (MusicResponsiveListItemRenderer) -> T? = { null },
    fromMusicTwoRowItemRenderer: (MusicTwoRowItemRenderer) -> T? = { null },
) = itemsPage(
    browseBody = BrowseBody(browseId = browseId, params = params),
    fromMusicResponsiveListItemRenderer = fromMusicResponsiveListItemRenderer,
    fromMusicTwoRowItemRenderer = fromMusicTwoRowItemRenderer
)

private fun <T : Innertube.Item> BrowseResponse.toItemsPage(
    fromMusicResponsiveListItemRenderer: (MusicResponsiveListItemRenderer) -> T?,
    fromMusicTwoRowItemRenderer: (MusicTwoRowItemRenderer) -> T?
): Innertube.ItemsPage<T>? {
    val sectionContents = mutableListOf<SectionListRenderer.Content>()
    contents?.sectionListRenderer?.contents.orEmpty().forEach { sectionContents.add(it) }
    contents?.singleColumnBrowseResultsRenderer?.tabs.orEmpty()
        .mapNotNull { it.tabRenderer?.content?.sectionListRenderer }
        .flatMap { it.contents.orEmpty() }
        .forEach { sectionContents.add(it) }
    contents?.twoColumnBrowseResultsRenderer?.tabs.orEmpty()
        .mapNotNull { it.tabRenderer?.content?.sectionListRenderer }
        .flatMap { it.contents.orEmpty() }
        .forEach { sectionContents.add(it) }
    contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer
        ?.contents
        .orEmpty()
        .forEach { sectionContents.add(it) }
    val sectionListRendererContent = sectionContents.firstOrNull {
        it.musicShelfRenderer != null || it.gridRenderer != null
    }

    return itemsPageFromMusicShelRendererOrGridRenderer(
        musicShelfRenderer = sectionListRendererContent
            ?.musicShelfRenderer,
        gridRenderer = sectionListRendererContent
            ?.gridRenderer,
        fromMusicResponsiveListItemRenderer = fromMusicResponsiveListItemRenderer,
        fromMusicTwoRowItemRenderer = fromMusicTwoRowItemRenderer,
    )
}

suspend fun <T : Innertube.Item> Innertube.itemsPageContinuation(
    continuationBody: ContinuationBody,
    fromMusicResponsiveListItemRenderer: (MusicResponsiveListItemRenderer) -> T? = { null },
    fromMusicTwoRowItemRenderer: (MusicTwoRowItemRenderer) -> T? = { null },
) = runCatchingNonCancellable {
    val requestContext = continuationBody.context.withVisitorData()
    val response = client.post(BROWSE) {
        setBody(continuationBody.copy(context = requestContext))
        applyContext(requestContext)
    }.body<ContinuationResponse>()

    itemsPageFromMusicShelRendererOrGridRenderer(
        musicShelfRenderer = response
            .continuationContents
            ?.musicShelfContinuation,
        gridRenderer = null,
        fromMusicResponsiveListItemRenderer = fromMusicResponsiveListItemRenderer,
        fromMusicTwoRowItemRenderer = fromMusicTwoRowItemRenderer,
    )
}

suspend fun <T : Innertube.Item> Innertube.itemsPageContinuation(
    continuation: String,
    fromMusicResponsiveListItemRenderer: (MusicResponsiveListItemRenderer) -> T? = { null },
    fromMusicTwoRowItemRenderer: (MusicTwoRowItemRenderer) -> T? = { null },
) = itemsPageContinuation(
    continuationBody = ContinuationBody(continuation = continuation),
    fromMusicResponsiveListItemRenderer = fromMusicResponsiveListItemRenderer,
    fromMusicTwoRowItemRenderer = fromMusicTwoRowItemRenderer
)

private fun <T : Innertube.Item> itemsPageFromMusicShelRendererOrGridRenderer(
    musicShelfRenderer: MusicShelfRenderer?,
    gridRenderer: GridRenderer?,
    fromMusicResponsiveListItemRenderer: (MusicResponsiveListItemRenderer) -> T?,
    fromMusicTwoRowItemRenderer: (MusicTwoRowItemRenderer) -> T?,
): Innertube.ItemsPage<T>? {
    return if (musicShelfRenderer != null) {
        Innertube.ItemsPage(
            continuation = musicShelfRenderer
                .continuations
                ?.firstOrNull()
                ?.nextContinuationData
                ?.continuation,
            items = musicShelfRenderer
                .contents
                ?.mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
                ?.mapNotNull(fromMusicResponsiveListItemRenderer)
        )
    } else if (gridRenderer != null) {
        Innertube.ItemsPage(
            continuation = null,
            items = gridRenderer
                .items
                ?.mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                ?.mapNotNull(fromMusicTwoRowItemRenderer)
        )
    } else null
}
suspend fun <T : Innertube.Item> Innertube.itemsPageAll(
    browseId: String,
    params: String? = null,
    maxPages: Int = 50,
    fromMusicResponsiveListItemRenderer: (MusicResponsiveListItemRenderer) -> T? = { null },
    fromMusicTwoRowItemRenderer: (MusicTwoRowItemRenderer) -> T? = { null },
): Result<Innertube.ItemsPage<T>>? = runCatchingNonCancellable {
    val firstPage = itemsPage(
        browseId = browseId,
        params = params,
        fromMusicResponsiveListItemRenderer = fromMusicResponsiveListItemRenderer,
        fromMusicTwoRowItemRenderer = fromMusicTwoRowItemRenderer
    )?.getOrNull() ?: return@runCatchingNonCancellable Innertube.ItemsPage<T>(emptyList(), null)

    val collected = LinkedHashMap<String, T>()
    firstPage.items.orEmpty().forEach { item ->
        val key = item.key.ifBlank { collected.size.toString() }
        collected.putIfAbsent(key, item)
    }

    var continuation = firstPage.continuation
    val seen = HashSet<String>()
    var pages = 0

    while (!continuation.isNullOrBlank() && continuation !in seen && pages < maxPages) {
        seen.add(continuation)
        val next = itemsPageContinuation(
            continuation = continuation,
            fromMusicResponsiveListItemRenderer = fromMusicResponsiveListItemRenderer,
            fromMusicTwoRowItemRenderer = fromMusicTwoRowItemRenderer
        )?.getOrNull() ?: break
        next.items.orEmpty().forEach { item ->
            val key = item.key.ifBlank { collected.size.toString() }
            collected.putIfAbsent(key, item)
        }
        continuation = next.continuation
        pages++
    }

    Innertube.ItemsPage(
        items = collected.values.toList(),
        continuation = continuation
    )
}
