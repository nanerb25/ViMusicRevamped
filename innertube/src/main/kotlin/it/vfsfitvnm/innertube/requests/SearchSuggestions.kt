package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.SearchSuggestionsResponse
import it.vfsfitvnm.innertube.models.bodies.SearchSuggestionsBody
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable

suspend fun Innertube.searchSuggestions(input: String) = runCatchingNonCancellable {
    val body = SearchSuggestionsBody(input = input)
    val requestContext = body.context.withVisitorData()
    val response = client.post(SEARCH_SUGGESTIONS) {
        setBody(body.copy(context = requestContext))
        applyContext(requestContext)
        mask("contents.searchSuggestionsSectionRenderer.contents.searchSuggestionRenderer.navigationEndpoint.searchEndpoint.query")
    }.body<SearchSuggestionsResponse>()

    response
        .contents
        ?.firstOrNull()
        ?.searchSuggestionsSectionRenderer
        ?.contents
        ?.mapNotNull { content ->
            content
                .searchSuggestionRenderer
                ?.navigationEndpoint
                ?.searchEndpoint
                ?.query
        }
}
