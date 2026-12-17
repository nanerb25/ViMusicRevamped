package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.Innertube.SearchFilter
import it.vfsfitvnm.innertube.models.BrowseResponse
import it.vfsfitvnm.innertube.models.ContinuationResponse
import it.vfsfitvnm.innertube.models.Context
import it.vfsfitvnm.innertube.models.MusicCarouselShelfRenderer
import it.vfsfitvnm.innertube.models.MusicShelfRenderer
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.models.bodies.ContinuationBody
import it.vfsfitvnm.innertube.models.highestQuality
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.from
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable

suspend fun Innertube.playlistPage(browseBody: BrowseBody): Result<Innertube.PlaylistOrAlbumPage>? =
    playlistPage(browseId = browseBody.browseId, params = browseBody.params, context = browseBody.context)

suspend fun Innertube.playlistPage(continuationBody: ContinuationBody) =
    playlistPageContinuation(continuationBody = continuationBody)

private suspend fun Innertube.fetchPlaylistOrAlbumPage(
    browseId: String,
    params: String? = null,
    context: Context = BrowseBody(browseId = browseId, params = params).context,
    allowFallback: Boolean = true
): Innertube.PlaylistOrAlbumPage {
    val isBrowseEndpointId = browseId.startsWith("VL") ||
        browseId.startsWith("MPREb_") ||
        browseId.startsWith("FEmusic_") ||
        browseId.startsWith("UC")
    val cleanBrowseId = if (isBrowseEndpointId) browseId else "VL$browseId"
    val rawPlaylistId = cleanBrowseId.removePrefix("VL")

    val body = BrowseBody(
        browseId = cleanBrowseId,
        params = params,
        context = context
    )
    val requestContext = body.context.withVisitorData()
    val response = client.post(BROWSE) {
        setBody(body.copy(context = requestContext))
        applyContext(requestContext)
    }.body<BrowseResponse>()

    val twoColumnContents = response.contents?.twoColumnBrowseResultsRenderer
    val singleColumnTabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs
        ?: twoColumnContents?.tabs

    val editableHeader = response.header?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer
        ?: twoColumnContents?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer
        ?: singleColumnTabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer

    val rawHeader = response.header?.musicResponsiveHeaderRenderer
        ?: twoColumnContents?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicResponsiveHeaderRenderer
        ?: singleColumnTabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicResponsiveHeaderRenderer

    val header = editableHeader ?: rawHeader

    val detailHeader = response.header?.musicDetailHeaderRenderer
    val immersiveHeader = response.header?.musicImmersiveHeaderRenderer
    val musicHeader = response.header?.musicHeaderRenderer

    val resolvedTitle = header?.title?.text
        ?: detailHeader?.title?.text
        ?: immersiveHeader?.title?.text
        ?: musicHeader?.title?.text

    val resolvedThumbnail = header?.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.highestQuality()
        ?: detailHeader?.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.highestQuality()
        ?: immersiveHeader?.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.highestQuality()
        ?: musicHeader?.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.highestQuality()

    val sectionContents = twoColumnContents?.secondaryContents?.sectionListRenderer?.contents?.takeIf { it.isNotEmpty() }
        ?: twoColumnContents?.tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.takeIf { it.isNotEmpty() }
        ?: singleColumnTabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.takeIf { it.isNotEmpty() }
        ?: response.contents?.sectionListRenderer?.contents?.takeIf { it.isNotEmpty() }
        ?: emptyList()

    val musicShelfRenderer = sectionContents
        .mapNotNull { it.musicShelfRenderer }
        .firstOrNull { !it.contents.isNullOrEmpty() }
        ?: sectionContents.firstNotNullOfOrNull { it.musicShelfRenderer }

    var songsPage = musicShelfRenderer?.toSongsPage()

    // Fallback 1: Check carousel shelves
    if (songsPage == null || songsPage.items.isNullOrEmpty()) {
        val carouselSongs = sectionContents
            .mapNotNull { it.musicCarouselShelfRenderer }
            .flatMap { it.contents.orEmpty() }
            .mapNotNull { it.musicResponsiveListItemRenderer }
            .mapNotNull { Innertube.SongItem.from(it) }

        if (carouselSongs.isNotEmpty()) {
            songsPage = Innertube.ItemsPage(
                items = carouselSongs,
                continuation = null
            )
        }
    }

    // Fallback 2: Header play/radio endpoint
    if (songsPage == null || songsPage.items.isNullOrEmpty()) {
        val headerPlayEndpoint = immersiveHeader?.playButton?.buttonRenderer?.navigationEndpoint
            ?: immersiveHeader?.startRadioButton?.buttonRenderer?.navigationEndpoint
            ?: musicHeader?.playButton?.buttonRenderer?.navigationEndpoint
            ?: musicHeader?.startRadioButton?.buttonRenderer?.navigationEndpoint

        val seedWatch = headerPlayEndpoint?.watchEndpoint
        val seedPlaylist = headerPlayEndpoint?.watchPlaylistEndpoint

        val headerNextResult = when {
            seedWatch != null -> nextPage(
                videoId = seedWatch.videoId,
                playlistId = seedWatch.playlistId ?: rawPlaylistId,
                params = seedWatch.params ?: params ?: "wAEB",
                playlistSetVideoId = seedWatch.playlistSetVideoId
            )?.getOrNull()
            seedPlaylist != null -> nextPage(
                playlistId = seedPlaylist.playlistId ?: rawPlaylistId,
                params = seedPlaylist.params ?: params ?: "wAEB"
            )?.getOrNull()
            else -> null
        }

        if (headerNextResult?.itemsPage?.items?.isNotEmpty() == true) {
            songsPage = headerNextResult.itemsPage
        }
    }

    // Fallback 3: Mix/Radio queues via /next
    if (songsPage == null || songsPage.items.isNullOrEmpty()) {
        val nextResult = nextPage(playlistId = rawPlaylistId, params = params)?.getOrNull()
            ?.takeIf { !it.itemsPage?.items.isNullOrEmpty() }
            ?: if (rawPlaylistId.startsWith("RD") && params != "wAEB") {
                nextPage(playlistId = rawPlaylistId, params = "wAEB")?.getOrNull()
            } else {
                null
            }

        if (nextResult?.itemsPage?.items?.isNotEmpty() == true) {
            songsPage = nextResult.itemsPage
        }
    }

    // Fallback 4: Search community/featured playlists by title
    if ((songsPage == null || songsPage.items.isNullOrEmpty()) &&
        rawPlaylistId.startsWith("RDCLAK") &&
        allowFallback &&
        !resolvedTitle.isNullOrBlank()
    ) {
        val featuredSearch = searchPage<Innertube.PlaylistItem>(
            query = resolvedTitle,
            params = SearchFilter.FeaturedPlaylist.value,
            fromMusicShelfRendererContent = Innertube.PlaylistItem::from
        )?.getOrNull()

        val communitySearch = if (featuredSearch?.items.isNullOrEmpty()) {
            searchPage<Innertube.PlaylistItem>(
                query = resolvedTitle,
                params = SearchFilter.CommunityPlaylist.value,
                fromMusicShelfRendererContent = Innertube.PlaylistItem::from
            )?.getOrNull()
        } else {
            null
        }

        val candidates = (featuredSearch?.items.orEmpty() + communitySearch?.items.orEmpty())
            .filterIsInstance<Innertube.PlaylistItem>()
            .filter { it.key != cleanBrowseId && it.key.removePrefix("VL") != rawPlaylistId }

        val bestMatch = candidates.firstOrNull {
            it.info?.name.equals(resolvedTitle, ignoreCase = true)
        } ?: candidates.firstOrNull()

        if (bestMatch != null) {
            val fallbackPage = fetchPlaylistOrAlbumPage(
                browseId = bestMatch.key,
                allowFallback = false
            )
            if (fallbackPage.songsPage?.items?.isNotEmpty() == true) {
                songsPage = fallbackPage.songsPage
            }
        }
    }

    val otherVersionsSection = sectionContents.getOrNull(1)?.takeIf { it.musicCarouselShelfRenderer != null }
    val relatedAlbumsSection = sectionContents.getOrNull(2)?.takeIf { it.musicCarouselShelfRenderer != null }
        ?: sectionContents.getOrNull(1)?.takeIf { it.musicCarouselShelfRenderer != null }

    val yearRegex = Regex("""^\d{4}$""")
    val resolvedYear = header?.subtitle?.runs?.firstNotNullOfOrNull { run ->
        run.text?.trim()?.takeIf { it.matches(yearRegex) }
    } ?: header?.secondSubtitle?.runs?.firstNotNullOfOrNull { run ->
        run.text?.trim()?.takeIf { it.matches(yearRegex) }
    } ?: detailHeader?.subtitle?.runs?.firstNotNullOfOrNull { run ->
        run.text?.trim()?.takeIf { it.matches(yearRegex) }
    }

    val straplineAuthors = header?.straplineTextOne?.runs
        ?.filter { !it.text.isNullOrBlank() && it.text != " • " }
        ?.map { Innertube.Info<it.vfsfitvnm.innertube.models.NavigationEndpoint.Endpoint.Browse>(it) }
        ?.filter { !it.name.isNullOrBlank() }

    val facepileAuthor = header?.facepile?.avatarStackViewModel?.text?.content
        ?.replace(Regex("(?i)^by\\s+"), "")
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?.let { listOf(Innertube.Info<it.vfsfitvnm.innertube.models.NavigationEndpoint.Endpoint.Browse>(name = it, endpoint = null)) }

    val subtitleAuthors = header?.subtitle?.splitBySeparator()?.getOrNull(1)
        ?.map { Innertube.Info<it.vfsfitvnm.innertube.models.NavigationEndpoint.Endpoint.Browse>(it) }
        ?.filter { info ->
            info.name?.let {
                !it.matches(yearRegex) &&
                !it.contains("song", ignoreCase = true) &&
                !it.contains("track", ignoreCase = true)
            } == true
        }

    val resolvedAuthors = straplineAuthors?.takeIf { it.isNotEmpty() }
        ?: facepileAuthor
        ?: subtitleAuthors

    return Innertube.PlaylistOrAlbumPage(
        title = resolvedTitle,
        thumbnail = resolvedThumbnail,
        authors = resolvedAuthors,
        year = resolvedYear,
        url = response.microformat?.microformatDataRenderer?.urlCanonical,
        songsPage = songsPage,
        otherVersions = otherVersionsSection
            ?.musicCarouselShelfRenderer
            ?.contents
            ?.mapNotNull { it.musicTwoRowItemRenderer }
            ?.mapNotNull { Innertube.AlbumItem.from(it) },
        relatedAlbums = relatedAlbumsSection
            ?.musicCarouselShelfRenderer
            ?.contents
            ?.mapNotNull { it.musicTwoRowItemRenderer }
            ?.mapNotNull { Innertube.AlbumItem.from(it) }
    )
}

suspend fun Innertube.playlistPage(
    browseId: String,
    params: String? = null,
    context: Context = BrowseBody(browseId = browseId, params = params).context
): Result<Innertube.PlaylistOrAlbumPage>? = runCatchingNonCancellable {
    val page = fetchPlaylistOrAlbumPage(browseId = browseId, params = params, context = context)
    val rawPlaylistId = browseId.removePrefix("VL")

    val allSongs = LinkedHashMap<String, Innertube.SongItem>()
    page.songsPage?.items.orEmpty().forEach { song ->
        val key = song.key.ifBlank { "${song.info?.name.orEmpty()}_${allSongs.size}" }
        allSongs.putIfAbsent(key, song)
    }

    val nextResult = nextPage(playlistId = rawPlaylistId, params = params)?.getOrNull()
    nextResult?.itemsPage?.items.orEmpty().forEach { song ->
        val key = song.key.ifBlank { "${song.info?.name.orEmpty()}_${allSongs.size}" }
        allSongs.putIfAbsent(key, song)
    }

    var nextContinuation = page.songsPage?.continuation ?: nextResult?.itemsPage?.continuation
    val seenContinuations = HashSet<String>()
    var pagesLoaded = 0

    while (!nextContinuation.isNullOrBlank() && nextContinuation !in seenContinuations && pagesLoaded < 50) {
        seenContinuations.add(nextContinuation)
        val pageResult = nextPage(continuation = nextContinuation)?.getOrNull()
            ?: playlistPageContinuation(ContinuationBody(continuation = nextContinuation))?.getOrNull()
            ?: break

        pageResult.items.orEmpty().forEach { song ->
            val key = song.key.ifBlank { "${song.info?.name.orEmpty()}_${allSongs.size}" }
            allSongs.putIfAbsent(key, song)
        }
        nextContinuation = pageResult.continuation
        pagesLoaded++
    }

    page.copy(
        songsPage = Innertube.ItemsPage(
            items = allSongs.values.toList(),
            continuation = null
        )
    )
}

suspend fun Innertube.playlistPageContinuation(continuationBody: ContinuationBody) = runCatchingNonCancellable {
    val requestContext = continuationBody.context.withVisitorData()
    val response = client.post(BROWSE) {
        setBody(continuationBody.copy(context = requestContext))
        parameter("continuation", continuationBody.continuation)
        parameter("ctoken", continuationBody.continuation)
        parameter("type", "next")
        applyContext(requestContext)
    }.body<ContinuationResponse>()

    response
        .continuationContents
        ?.musicShelfContinuation
        ?.toSongsPage()
}

suspend fun Innertube.fetchAllPlaylistSongs(
    initialPage: Innertube.PlaylistOrAlbumPage,
    maxPages: Int = 50
): Innertube.ItemsPage<Innertube.SongItem> {
    val allSongs = LinkedHashMap<String, Innertube.SongItem>()
    initialPage.songsPage?.items.orEmpty().forEach { song ->
        val key = song.key.ifBlank { "${song.info?.name.orEmpty()}_${allSongs.size}" }
        allSongs.putIfAbsent(key, song)
    }

    var nextContinuation = initialPage.songsPage?.continuation
    val seenContinuations = HashSet<String>()
    var pagesLoaded = 0

    while (!nextContinuation.isNullOrBlank() && nextContinuation !in seenContinuations && pagesLoaded < maxPages) {
        seenContinuations.add(nextContinuation)
        val pageResult = nextPage(continuation = nextContinuation)?.getOrNull() ?: break
        pageResult.items.orEmpty().forEach { song ->
            val key = song.key.ifBlank { "${song.info?.name.orEmpty()}_${allSongs.size}" }
            allSongs.putIfAbsent(key, song)
        }
        nextContinuation = pageResult.continuation
        pagesLoaded++
    }

    return Innertube.ItemsPage(
        items = allSongs.values.toList(),
        continuation = nextContinuation
    )
}

private fun MusicShelfRenderer?.toSongsPage() = Innertube.ItemsPage(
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
