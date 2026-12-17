package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.BrowseResponse
import it.vfsfitvnm.innertube.models.MusicCarouselShelfRenderer
import it.vfsfitvnm.innertube.models.MusicShelfRenderer
import it.vfsfitvnm.innertube.models.MusicTwoRowItemRenderer
import it.vfsfitvnm.innertube.models.SectionListRenderer
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.highestQuality
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.from
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable

suspend fun Innertube.artistPage(browseId: String): Result<Innertube.ArtistPage>? =
    runCatchingNonCancellable {
        val body = BrowseBody(
            localized = false,
            browseId = browseId
        )
        val requestContext = body.context.withVisitorData()
        val response = client.post(BROWSE) {
            setBody(body.copy(context = requestContext))
            applyContext(requestContext)
            mask("contents,header")
        }.body<BrowseResponse>()

        // Music artist pages have appeared as single-column tabs, two-column browse results,
        // and a direct section list. Collect every form before looking up page sections.
        val sectionLists = mutableListOf<SectionListRenderer>()
        response.contents?.sectionListRenderer?.let { sectionLists.add(it) }
        response.contents
            ?.singleColumnBrowseResultsRenderer
            ?.tabs
            .orEmpty()
            .mapNotNull { it.tabRenderer?.content?.sectionListRenderer }
            .forEach { sectionLists.add(it) }
        response.contents
            ?.twoColumnBrowseResultsRenderer
            ?.tabs
            .orEmpty()
            .mapNotNull { it.tabRenderer?.content?.sectionListRenderer }
            .forEach { sectionLists.add(it) }
        response.contents
            ?.twoColumnBrowseResultsRenderer
            ?.secondaryContents
            ?.sectionListRenderer
            ?.let { sectionLists.add(it) }

        val sections = sectionLists
            .flatMap { it.contents.orEmpty() }
            .distinct()

        fun SectionListRenderer.Content.titleText(): String? =
            musicCarouselShelfRenderer
                ?.header
                ?.musicCarouselShelfBasicHeaderRenderer
                ?.title
                ?.text
                ?: musicShelfRenderer?.title?.text

        fun findSection(matcher: (String) -> Boolean): SectionListRenderer.Content? =
            sections.firstOrNull { section ->
                section.titleText()?.trim()?.let(matcher) == true
            }

        fun SectionListRenderer.Content.twoRowItems(): List<MusicTwoRowItemRenderer>? =
            musicCarouselShelfRenderer
                ?.contents
                ?.mapNotNull(MusicCarouselShelfRenderer.Content::musicTwoRowItemRenderer)
                ?: gridRenderer
                    ?.items
                    ?.mapNotNull { it.musicTwoRowItemRenderer }

        val immersiveHeader = response.header?.musicImmersiveHeaderRenderer
        val responsiveHeader = response.header?.musicResponsiveHeaderRenderer
            ?: sections.mapNotNull { it.musicResponsiveHeaderRenderer }.firstOrNull()
        val detailHeader = response.header?.musicDetailHeaderRenderer
        val genericHeader = response.header?.musicHeaderRenderer

        val artistName = immersiveHeader?.title?.text
            ?: responsiveHeader?.title?.text
            ?: genericHeader?.title?.text
            ?: detailHeader?.title?.text

        val songsSection = findSection {
            it.equals("Top songs", ignoreCase = true) ||
                it.startsWith("Top songs ·", ignoreCase = true)
        }
        val albumsSection = findSection { it.equals("Albums", ignoreCase = true) }
        val singlesSection = findSection {
            it.equals("Singles & EPs", ignoreCase = true) ||
                it.equals("Singles and EPs", ignoreCase = true)
        }
        val playlistsSection = findSection {
            it.equals("Playlists by $artistName", ignoreCase = true) ||
                it.startsWith("Playlists by ", ignoreCase = true)
        }
        val featuredPlaylistsSection = findSection { it.equals("Featured on", ignoreCase = true) }
        val relatedArtistsSection = findSection {
            it.equals("Fans might also like", ignoreCase = true) ||
                it.equals("Fans also like", ignoreCase = true) ||
                it.equals("Similar artists", ignoreCase = true)
        }

        val songs = songsSection
            ?.musicShelfRenderer
            ?.contents
            ?.mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
            ?.mapNotNull(Innertube.SongItem::from)
            ?.takeIf { it.isNotEmpty() }
            ?: songsSection
                ?.musicCarouselShelfRenderer
                ?.contents
                ?.mapNotNull(MusicCarouselShelfRenderer.Content::musicResponsiveListItemRenderer)
                ?.mapNotNull(Innertube.SongItem::from)

        val subscriberCountText = immersiveHeader
            ?.subscriptionButton
            ?.subscribeButtonRenderer
            ?.subscriberCountText
            ?.text

        val description = immersiveHeader?.description?.text
            ?.takeIf(String::isNotBlank)
            ?: genericHeader?.description?.text?.takeIf(String::isNotBlank)
            ?: sections.asSequence()
                .mapNotNull { it.musicDescriptionShelfRenderer?.description?.text }
                .firstOrNull(String::isNotBlank)

        val thumbnailRenderer = immersiveHeader?.foregroundThumbnail
            ?: immersiveHeader?.thumbnail
            ?: responsiveHeader?.thumbnail
            ?: genericHeader?.thumbnail
            ?: detailHeader?.thumbnail

        Innertube.ArtistPage(
            name = artistName,
            subscribersCountText = subscriberCountText,
            description = description,
            thumbnail = thumbnailRenderer
                ?.musicThumbnailRenderer
                ?.thumbnail
                ?.thumbnails
                ?.highestQuality(),
            shuffleEndpoint = immersiveHeader
                ?.playButton
                ?.buttonRenderer
                ?.navigationEndpoint
                ?.watchEndpoint
                ?: genericHeader
                    ?.playButton
                    ?.buttonRenderer
                    ?.navigationEndpoint
                    ?.watchEndpoint,
            radioEndpoint = immersiveHeader
                ?.startRadioButton
                ?.buttonRenderer
                ?.navigationEndpoint
                ?.watchEndpoint
                ?: genericHeader
                    ?.startRadioButton
                    ?.buttonRenderer
                    ?.navigationEndpoint
                    ?.watchEndpoint,
            songs = run {
                val moreSongsBrowseId = songsSection
                    ?.musicShelfRenderer
                    ?.bottomEndpoint
                    ?.browseEndpoint
                    ?.browseId
                    ?: songsSection
                        ?.musicCarouselShelfRenderer
                        ?.header
                        ?.musicCarouselShelfBasicHeaderRenderer
                        ?.moreContentButton
                        ?.buttonRenderer
                        ?.navigationEndpoint
                        ?.browseEndpoint
                        ?.browseId

                val moreSongsParams = songsSection
                    ?.musicShelfRenderer
                    ?.bottomEndpoint
                    ?.browseEndpoint
                    ?.params
                    ?: songsSection
                        ?.musicCarouselShelfRenderer
                        ?.header
                        ?.musicCarouselShelfBasicHeaderRenderer
                        ?.moreContentButton
                        ?.buttonRenderer
                        ?.navigationEndpoint
                        ?.browseEndpoint
                        ?.params

                if (!moreSongsBrowseId.isNullOrBlank()) {
                    val expanded = if (moreSongsBrowseId.startsWith("VL") || moreSongsBrowseId.startsWith("OLAK5uy_")) {
                        playlistPage(browseId = moreSongsBrowseId, params = moreSongsParams)?.getOrNull()?.let { page ->
                            if (page.songsPage?.continuation != null) {
                                fetchAllPlaylistSongs(page).items
                            } else {
                                page.songsPage?.items
                            }
                        }
                    } else {
                        itemsPageAll(
                            browseId = moreSongsBrowseId,
                            params = moreSongsParams,
                            fromMusicResponsiveListItemRenderer = { renderer -> Innertube.SongItem.from(renderer) }
                        )?.getOrNull()?.items
                    }
                    expanded?.takeIf { it.isNotEmpty() } ?: songs
                } else {
                    songs
                }
            },
            songsEndpoint = songsSection
                ?.musicShelfRenderer
                ?.bottomEndpoint
                ?.browseEndpoint
                ?: songsSection
                    ?.musicCarouselShelfRenderer
                    ?.header
                    ?.musicCarouselShelfBasicHeaderRenderer
                    ?.moreContentButton
                    ?.buttonRenderer
                    ?.navigationEndpoint
                    ?.browseEndpoint,
            albums = albumsSection
                ?.twoRowItems()
                ?.mapNotNull(Innertube.AlbumItem::from),
            albumsEndpoint = albumsSection
                ?.musicCarouselShelfRenderer
                ?.header
                ?.musicCarouselShelfBasicHeaderRenderer
                ?.moreContentButton
                ?.buttonRenderer
                ?.navigationEndpoint
                ?.browseEndpoint,
            singles = singlesSection
                ?.twoRowItems()
                ?.mapNotNull(Innertube.AlbumItem::from),
            singlesEndpoint = singlesSection
                ?.musicCarouselShelfRenderer
                ?.header
                ?.musicCarouselShelfBasicHeaderRenderer
                ?.moreContentButton
                ?.buttonRenderer
                ?.navigationEndpoint
                ?.browseEndpoint,
            playlists = playlistsSection
                ?.twoRowItems()
                ?.mapNotNull(Innertube.PlaylistItem::from),
            featuredPlaylists = featuredPlaylistsSection
                ?.twoRowItems()
                ?.mapNotNull(Innertube.PlaylistItem::from),
            relatedArtists = relatedArtistsSection
                ?.twoRowItems()
                ?.mapNotNull(Innertube.ArtistItem::from)
        )
    }
