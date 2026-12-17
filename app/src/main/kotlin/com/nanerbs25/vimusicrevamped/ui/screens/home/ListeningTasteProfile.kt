@file:OptIn(kotlin.ExperimentalStdlibApi::class)

package com.nanerbs25.vimusicrevamped.ui.screens.home

import com.nanerbs25.vimusicrevamped.models.Album
import com.nanerbs25.vimusicrevamped.models.PlaylistPreview
import com.nanerbs25.vimusicrevamped.models.Song
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.relatedPage
import it.vfsfitvnm.innertube.requests.searchPage
import it.vfsfitvnm.innertube.utils.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class ListeningTasteProfile(
    val mostPlayed: List<Song>,
    val recentlyPlayed: List<Song>,
    val favorites: List<Song>,
    val recentSongs: List<Song>,
    val bookmarkedArtistNames: Set<String>,
    val mostListenedAlbums: List<Album> = emptyList(),
    val mostListenedPlaylists: List<PlaylistPreview> = emptyList(),
    val directPlaylistTastes: List<PlaylistTaste> = emptyList(),
    val directPlaylistSongTastes: List<PlaylistSongTaste> = emptyList()
)

data class PlaylistTaste(
    val browseId: String,
    val name: String,
    val playTimeMs: Long
)

data class PlaylistSongTaste(
    val videoId: String,
    val playTimeMs: Long
)

val artistSplitRegex = Regex("""\s*(?:,|&|feat\.?|ft\.?|×| x )\s*""", RegexOption.IGNORE_CASE)

fun extractArtistTokens(raw: String?): List<String> {
    val normalized = raw?.trim()?.lowercase().orEmpty()
    if (normalized.isEmpty()) return emptyList()
    return buildList {
        add(normalized)
        artistSplitRegex.split(normalized)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .forEach(::add)
    }.distinct()
}

fun selectTasteSeeds(profile: ListeningTasteProfile, refreshEpoch: Int = 0): List<String> {
    val recentPool = (profile.recentlyPlayed + profile.recentSongs).distinctBy(Song::id)
    val corePool = (profile.mostPlayed + profile.favorites.take(10)).distinctBy(Song::id)

    val combinedPool = buildList {
        val maxLen = maxOf(recentPool.size, corePool.size)
        for (i in 0 until maxLen) {
            recentPool.getOrNull(i)?.let(::add)
            corePool.getOrNull(i)?.let(::add)
        }
    }.distinctBy(Song::id)

    if (combinedPool.isEmpty() && profile.directPlaylistSongTastes.isEmpty()) return emptyList()

    val rotatedPool = if (refreshEpoch > 0 && combinedPool.size > 3) {
        val shift = (refreshEpoch * 2) % combinedPool.size
        combinedPool.drop(shift) + combinedPool.take(shift)
    } else {
        combinedPool
    }

    val chosenIds = profile.directPlaylistSongTastes
        .take(1)
        .mapTo(mutableListOf(), PlaylistSongTaste::videoId)
    val seenArtists = mutableSetOf<String>()

    for (song in rotatedPool) {
        if (chosenIds.size >= 3) break
        val primaryArtist = extractArtistTokens(song.artistsText).firstOrNull()
        if (primaryArtist == null || seenArtists.add(primaryArtist)) {
            chosenIds.add(song.id)
        }
    }

    for (song in rotatedPool) {
        if (chosenIds.size >= 3) break
        if (song.id !in chosenIds) {
            chosenIds.add(song.id)
        }
    }

    return chosenIds
}

suspend fun fetchPersonalizedRelatedPage(
    seeds: List<String>,
    profile: ListeningTasteProfile
): Result<Innertube.RelatedPage?> = withContext(Dispatchers.IO) {
    val results = if (seeds.isEmpty()) emptyList() else {
        coroutineScope {
            seeds.map { seedId ->
                async { Innertube.relatedPage(videoId = seedId) }
            }.awaitAll()
        }
    }

    val relatedPages = results.mapNotNull { it?.getOrNull() }
    val needsSongs = relatedPages.none { !it.songs.isNullOrEmpty() }
    val needsAlbums = relatedPages.none { !it.albums.isNullOrEmpty() }
    val needsPlaylists = relatedPages.none { !it.playlists.isNullOrEmpty() }
    val songSearchQueries = buildList {
        (profile.mostPlayed + profile.recentlyPlayed + profile.favorites)
            .distinctBy(Song::id)
            .take(3)
            .forEach { song ->
                add("${song.title} ${song.artistsText.orEmpty()}".trim())
            }
    }
        .filter(String::isNotBlank)
        .distinct()
        .take(3)
        .ifEmpty { listOf("trending music", "popular music") }

    val albumSearchQueries = buildList {
        profile.mostListenedAlbums.take(3).forEach { album ->
            add("${album.title.orEmpty()} ${album.authorsText.orEmpty()}".trim())
        }
        addAll(songSearchQueries)
    }.filter(String::isNotBlank).distinct().take(3).ifEmpty { listOf("popular albums") }

    val playlistSearchQueries = buildList {
        profile.directPlaylistTastes.take(5).forEach { add(it.name) }
        profile.mostListenedPlaylists.take(5).forEach { add(it.playlist.name) }
        profile.directPlaylistSongTastes.take(2).forEach { taste ->
            addAll((profile.mostPlayed + profile.recentlyPlayed).firstOrNull { it.id == taste.videoId }
                ?.let { listOf("${it.title} ${it.artistsText.orEmpty()}".trim()) }
                .orEmpty())
        }
        addAll(songSearchQueries)
    }.filter(String::isNotBlank).distinct().take(3).ifEmpty { listOf("popular music mixes") }

    val (searchedSongs, searchedAlbums, searchedPlaylists) = coroutineScope {
        val songs = async {
            if (!needsSongs) emptyList() else {
                val found = mutableListOf<Innertube.SongItem>()
                for (query in songSearchQueries) {
                    found += Innertube.searchPage(
                        query = query,
                        params = Innertube.SearchFilter.Song.value,
                        fromMusicShelfRendererContent = Innertube.SongItem::from
                    )?.getOrNull()?.items.orEmpty()
                }
                if (found.isEmpty()) {
                    for (fallbackQuery in listOf("trending songs", "popular hits", "top music")) {
                        found += Innertube.searchPage(
                            query = fallbackQuery,
                            params = Innertube.SearchFilter.Song.value,
                            fromMusicShelfRendererContent = Innertube.SongItem::from
                        )?.getOrNull()?.items.orEmpty()
                        if (found.isNotEmpty()) break
                    }
                }
                found
            }
        }
        val albums = async {
            if (!needsAlbums) emptyList() else {
                val found = mutableListOf<Innertube.AlbumItem>()
                for (query in albumSearchQueries) {
                    found += Innertube.searchPage(
                        query = query,
                        params = Innertube.SearchFilter.Album.value,
                        fromMusicShelfRendererContent = Innertube.AlbumItem::from
                    )?.getOrNull()?.items.orEmpty()
                }
                found
            }
        }
        val playlists = async {
            if (!needsPlaylists) emptyList() else {
                val found = mutableListOf<Innertube.PlaylistItem>()
                for (query in playlistSearchQueries) {
                    found += Innertube.searchPage(
                        query = query,
                        params = Innertube.SearchFilter.FeaturedPlaylist.value,
                        fromMusicShelfRendererContent = Innertube.PlaylistItem::from
                    )?.getOrNull()?.items.orEmpty()
                    found += Innertube.searchPage(
                        query = query,
                        params = Innertube.SearchFilter.CommunityPlaylist.value,
                        fromMusicShelfRendererContent = Innertube.PlaylistItem::from
                    )?.getOrNull()?.items.orEmpty()
                }
                found.distinctBy(Innertube.PlaylistItem::key)
            }
        }
        Triple(songs.await(), albums.await(), playlists.await())
    }

    val pages = relatedPages + Innertube.RelatedPage(
        songs = searchedSongs.ifEmpty { null },
        albums = searchedAlbums.ifEmpty { null },
        playlists = searchedPlaylists.ifEmpty { null }
    )
    if (pages.none {
            !it.songs.isNullOrEmpty() || !it.albums.isNullOrEmpty() ||
                !it.artists.isNullOrEmpty() || !it.playlists.isNullOrEmpty()
        }
    ) {
        return@withContext results.firstOrNull { it?.isFailure == true } ?: Result.success(null)
    }

    val artistWeights = mutableMapOf<String, Float>()
    profile.mostPlayed.forEachIndexed { index, song ->
        val weight = (3.0f - index * 0.1f).coerceAtLeast(1.0f)
        extractArtistTokens(song.artistsText).forEach { token ->
            artistWeights[token] = maxOf(artistWeights[token] ?: 0f, weight)
        }
    }
    profile.recentlyPlayed.forEachIndexed { index, song ->
        val weight = (2.8f - index * 0.15f).coerceAtLeast(1.0f)
        extractArtistTokens(song.artistsText).forEach { token ->
            artistWeights[token] = (artistWeights[token] ?: 0f) + weight
        }
    }
    profile.favorites.forEach { song ->
        extractArtistTokens(song.artistsText).forEach { token ->
            artistWeights[token] = (artistWeights[token] ?: 0f) + 2.0f
        }
    }
    profile.mostListenedAlbums.forEachIndexed { index, album ->
        val weight = (2.6f - index * 0.15f).coerceAtLeast(1.0f)
        extractArtistTokens(album.authorsText).forEach { token ->
            artistWeights[token] = (artistWeights[token] ?: 0f) + weight
        }
    }
    profile.recentSongs.forEach { song ->
        extractArtistTokens(song.artistsText).forEach { token ->
            artistWeights[token] = (artistWeights[token] ?: 0f) + 1.0f
        }
    }
    profile.bookmarkedArtistNames.forEach { token ->
        artistWeights[token] = (artistWeights[token] ?: 0f) + 3.0f
    }

    val topPlayedIds = profile.mostPlayed.take(5).mapTo(mutableSetOf(), Song::id)
    val albumTitleWeights = buildMap {
        profile.mostListenedAlbums.forEachIndexed { index, album ->
            album.title?.trim()?.lowercase()?.takeIf(String::isNotEmpty)?.let { title ->
                put(title, (2.4f - index * 0.15f).coerceAtLeast(1f))
            }
        }
    }
    val playlistTitleWeights = buildMap {
        profile.mostListenedPlaylists.forEachIndexed { index, playlist ->
            put(playlist.playlist.name.trim().lowercase(), (2.0f - index * 0.1f).coerceAtLeast(1f))
        }
        profile.directPlaylistTastes.forEachIndexed { index, playlist ->
            put(playlist.name.trim().lowercase(), (3.2f - index * 0.15f).coerceAtLeast(1f))
        }
    }

    fun scorePreferredTitle(title: String?, weights: Map<String, Float>): Float {
        val normalizedTitle = title?.trim()?.lowercase().orEmpty()
        if (normalizedTitle.isEmpty()) return 0f
        return weights.entries.maxOfOrNull { (preferredTitle, weight) ->
            if (preferredTitle.isNotEmpty() &&
                (normalizedTitle.contains(preferredTitle) || preferredTitle.contains(normalizedTitle))
            ) weight else 0f
        } ?: 0f
    }

    fun scoreAuthors(authors: List<Innertube.Info<*>>?): Float {
        if (authors.isNullOrEmpty()) return 0f
        var best = 0f
        for (author in authors) {
            for (token in extractArtistTokens(author.name)) {
                best = maxOf(best, artistWeights[token] ?: 0f)
            }
        }
        return best
    }

    val songEntries = linkedMapOf<String, Pair<Innertube.SongItem, Float>>()
    pages.forEach { page ->
        page.songs?.forEachIndexed { index, song ->
            val rankScore = 1.5f / (index + 1)
            val affinityScore = scoreAuthors(song.authors) * 0.35f
            val repeatPenalty = if (song.key in topPlayedIds) -1.0f else 0f
            val existing = songEntries[song.key]
            val newScore = (existing?.second ?: 0f) + 1.0f + rankScore + affinityScore + repeatPenalty
            songEntries[song.key] = (existing?.first ?: song) to newScore
        }
    }

    val albumEntries = linkedMapOf<String, Pair<Innertube.AlbumItem, Float>>()
    pages.forEach { page ->
        page.albums?.forEachIndexed { index, album ->
            val rankScore = 1.2f / (index + 1)
            val affinityScore = scoreAuthors(album.authors) * 0.35f +
                scorePreferredTitle(album.info?.name, albumTitleWeights)
            val existing = albumEntries[album.key]
            val newScore = (existing?.second ?: 0f) + 1.0f + rankScore + affinityScore
            albumEntries[album.key] = (existing?.first ?: album) to newScore
        }
    }

    val artistEntries = linkedMapOf<String, Pair<Innertube.ArtistItem, Float>>()
    pages.forEach { page ->
        page.artists?.forEachIndexed { index, artist ->
            val rankScore = 1.2f / (index + 1)
            val nameTokens = extractArtistTokens(artist.info?.name)
            val affinityScore = (nameTokens.maxOfOrNull { artistWeights[it] ?: 0f } ?: 0f) * 0.35f
            val existing = artistEntries[artist.key]
            val newScore = (existing?.second ?: 0f) + 1.0f + rankScore + affinityScore
            artistEntries[artist.key] = (existing?.first ?: artist) to newScore
        }
    }

    val playlistEntries = linkedMapOf<String, Pair<Innertube.PlaylistItem, Float>>()
    pages.forEach { page ->
        page.playlists?.forEachIndexed { index, playlist ->
            val rankScore = 1.2f / (index + 1)
            val ytmBonus = if (playlist.channel?.name == "YouTube Music") 0.5f else 0f
            val tasteScore = scorePreferredTitle(playlist.info?.name, playlistTitleWeights)
            val existing = playlistEntries[playlist.key]
            val newScore = (existing?.second ?: 0f) + 1.0f + rankScore + ytmBonus + tasteScore
            playlistEntries[playlist.key] = (existing?.first ?: playlist) to newScore
        }
    }

    Result.success(
        Innertube.RelatedPage(
            songs = songEntries.values.sortedByDescending { it.second }.map { it.first }.ifEmpty { null },
            albums = albumEntries.values.sortedByDescending { it.second }.map { it.first }.ifEmpty { null },
            artists = artistEntries.values.sortedByDescending { it.second }.map { it.first }.ifEmpty { null },
            playlists = playlistEntries.values.sortedByDescending { it.second }.map { it.first }.ifEmpty { null }
        )
    )
}
