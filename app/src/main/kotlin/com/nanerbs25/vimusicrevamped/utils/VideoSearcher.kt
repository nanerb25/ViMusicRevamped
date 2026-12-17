package com.nanerbs25.vimusicrevamped.utils

import android.util.Log
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.PlayerBody
import it.vfsfitvnm.innertube.requests.player
import it.vfsfitvnm.innertube.requests.searchPage
import it.vfsfitvnm.innertube.utils.from
import java.io.IOException
import java.text.Normalizer
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VideoSearcher {
    private const val TAG = "VideoSearcher"
    private const val MAX_CANDIDATES_TO_PROBE = 8
    private const val MAX_PROBES_PER_QUERY = 4
    private const val MIN_MATCH_SCORE = 30
    private const val STRONG_MATCH_SCORE = 140

    private val noiseTagRegex = Regex(
        """[\(\[]\s*(?:official\s*(?:music\s*)?video|official\s*audio|audio|visualizer|lyric(?:s)?(?:\s*video)?|m/?v|hd|4k|hq|explicit|clean|deluxe(?:\s*edition)?|bonus\s*track|mono|stereo|remaster(?:ed)?(?:\s+\d{4})?)\b[^\)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val trailingDashNoiseRegex = Regex(
        """\s*[-–—|]\s*(?:official\s*(?:music\s*)?video|official\s*audio|lyric(?:s)?(?:\s*video)?|remaster(?:ed)?(?:\s+\d{4})?|explicit|clean|bonus\s+track|deluxe(?:\s+edition)?)$""",
        RegexOption.IGNORE_CASE
    )
    private val subtitleNoiseRegex = Regex(
        """[\(\[]\s*(?:(?:eng(?:lish)?|jpn|japanese|kor(?:ean)?|chn|chinese|esp|spanish|han|rom)(?:\s*[/,&+]\s*(?:eng(?:lish)?|jpn|japanese|kor(?:ean)?|chn|chinese|esp|spanish|han|rom))*\s+)?(?:sub(?:s|titles?)?|captions?|cc)\s*[\)\]]|\b(?:eng(?:lish)?|jpn|japanese|kor(?:ean)?|chn|chinese|esp|spanish)\s+sub(?:s|titles?)?\b""",
        RegexOption.IGNORE_CASE
    )
    private val candidateFeatRegex = Regex(
        """\b(?:feat\.?|ft\.?|featuring)\s+([^)\]\-|–—/]+)""",
        RegexOption.IGNORE_CASE
    )
    private val parenWithRegex = Regex(
        """[\(\[]\s*with\s+([^)\]]+)[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val trailingOfGroupRegex = Regex("""\s+of\s+[^,&/]+$""", RegexOption.IGNORE_CASE)
    private val parenGroupRegex = Regex("""[\(\[]\s*([^\)\]]+)\s*[\)\]]""")
    private val artistSplitRegex = Regex(
        """\s*(?:,|&|/|;|\bfeat\.?\b|\bft\.?\b|\bwith\b|\s[x×]\s)\s*""",
        RegexOption.IGNORE_CASE
    )
    private val digitSeparatorRegex = Regex("""(?<=\d),(?=\d)""")
    private val conjunctionSymbolRegex = Regex("""[+&]""")
    private val topicSuffixRegex = Regex("""\s*-\s*topic\s*$""", RegexOption.IGNORE_CASE)
    private val channelSuffixRegex = Regex("""\s*(?:vevo|official)\s*$""", RegexOption.IGNORE_CASE)
    private val combiningMarksRegex = Regex("""\p{Mn}+""")
    private val nonAlnumRegex = Regex("""[^\p{L}\p{N}\s]""")
    private val multiSpaceRegex = Regex("""\s+""")
    private val cjkRegex = Regex("""[\u3040-\u30FF\u3400-\u4DBF\u4E00-\u9FFF\uAC00-\uD7AF]""")

    private val titleStopwords = setOf("the", "a", "an", "of", "and", "in", "on", "to", "for", "ver", "version")
    private val ignoredArtistAliases = setOf("the", "various artists", "official", "vevo", "topic")

    private val languageVariantPhrases = listOf(
        "english version", "english ver", "full english", "eng version", "eng ver",
        "english dub", "english cover",
        "japanese version", "japanese ver", "jp version", "jp ver", "jpn version", "jpn ver",
        "korean version", "korean ver", "kr version", "kr ver", "kor version", "kor ver",
        "chinese version", "chinese ver", "cn version", "cn ver", "chn version", "chn ver",
        "mandarin version", "mandarin ver",
        "spanish version", "spanish ver", "esp version", "esp ver",
        "tagalog version", "tagalog ver", "filipino version", "filipino ver",
        "global version", "international version", "twin ver",
        "instrumental version", "acoustic version", "sped up", "slowed down"
    )
    private val languageSingleTerms = listOf(
        "english", "japanese", "korean", "chinese", "mandarin", "cantonese",
        "spanish", "tagalog", "filipino", "hindi", "thai", "indonesian", "vietnamese"
    )
    private val versionModifierTerms = listOf(
        "edit", "remix", "flip", "bootleg", "rework", "mashup", "vip",
        "acoustic", "orchestral", "symphonic", "unplugged",
        "slowed", "nightcore", "lofi", "lo fi"
    )
    private val strongPenaltyTerms = listOf(
        "cover", "karaoke", "instrumental", "reaction", "8d", "1 hour", "10 hour",
        "teaser", "trailer", "shorts", "making of", "behind the scenes",
        "dance practice", "fancam", "unboxing", "review", "tutorial", "parody"
    )
    private val mildPenaltyTerms = listOf(
        "audio", "live", "concert", "tour", "stage", "loop"
    )

    private data class CandidateMatch(
        val id: String,
        val score: Int,
        val hasVariantMismatch: Boolean,
        val debugLabel: String
    )

    private enum class Playability {
        ADAPTIVE,
        MUXED_ONLY,
        UNPLAYABLE,
        NETWORK_ERROR
    }

    suspend fun findMusicVideo(
        title: String,
        artist: String,
        excludeVideoId: String? = null,
        expectedDurationMs: Long? = null,
        counterpartLookup: (suspend (String) -> String?)? = null
    ): Result<String> {
        return try {
            val videoId = resolveMusicVideoId(
                title = title,
                artist = artist,
                excludeVideoId = excludeVideoId,
                expectedDurationMs = expectedDurationMs,
                counterpartLookup = counterpartLookup
            )
            Result.success(videoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private suspend fun resolveMusicVideoId(
        title: String,
        artist: String,
        excludeVideoId: String?,
        expectedDurationMs: Long?,
        counterpartLookup: (suspend (String) -> String?)?
    ): String {
        if (!excludeVideoId.isNullOrBlank() && counterpartLookup != null) {
            val counterpartId = try {
                counterpartLookup(excludeVideoId)?.takeIf { it.isNotBlank() && it != excludeVideoId }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
            if (counterpartId != null) {
                when (probePlayability(counterpartId)) {
                    Playability.ADAPTIVE, Playability.MUXED_ONLY -> {
                        Log.d(TAG, "Counterpart hit: $excludeVideoId -> $counterpartId")
                        return counterpartId
                    }
                    else -> Log.d(TAG, "Counterpart $counterpartId unplayable, falling back to search")
                }
            }
        }

        val cleanTitle = cleanQueryTitle(title)
        val cleanArtist = artist.replace(topicSuffixRegex, "").trim()

        if (cleanTitle.isBlank()) {
            throw IllegalStateException("No videos found")
        }

        val queryFriendlyTitle = cleanTitle.replace(digitSeparatorRegex, "")
        val cleanPrimaryArtist = extractPrimaryArtist(cleanArtist)
            .replace(conjunctionSymbolRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim()

        val normalizedOriginalTitle = normalizeText(title)
        val normalizedOriginalArtist = normalizeText(cleanArtist)
        val requestedCombined = "$normalizedOriginalTitle $normalizedOriginalArtist".trim()
        val normalizedCleanTitle = normalizeText(cleanTitle)
        val allTitleTokens = normalizedCleanTitle.split(" ").filter { it.length >= 2 }
            .ifEmpty { normalizedCleanTitle.split(" ").filter { it.isNotBlank() } }
        val titleTokens = allTitleTokens.filterNot { it in titleStopwords }.ifEmpty { allTitleTokens }
        val artistParts = extractArtistParts(cleanArtist)

        val queries = listOfNotNull(
            "$cleanTitle $cleanArtist".trim().takeIf { it.isNotBlank() },
            "$queryFriendlyTitle $cleanPrimaryArtist".trim().takeIf { cleanPrimaryArtist.isNotBlank() },
            "$cleanTitle $cleanArtist official video".trim().takeIf { it.isNotBlank() },
            "$queryFriendlyTitle $cleanPrimaryArtist music video".trim().takeIf { cleanPrimaryArtist.isNotBlank() }
        ).distinct()

        val probedIds = HashSet<String>()
        var bestAdaptiveId: String? = null
        var bestAdaptiveScore = Int.MIN_VALUE
        var bestMuxedId: String? = null
        var bestMuxedScore = Int.MIN_VALUE
        var anySearchSucceeded = false
        var hadNetworkFailure = false
        var probedCount = 0

        for (query in queries) {
            val items = searchVideos(query)
            if (items == null) {
                hadNetworkFailure = true
                continue
            }
            anySearchSucceeded = true
            if (items.isEmpty()) {
                Log.d(TAG, "Raw query='$query' returned 0 items")
                continue
            }

            Log.d(
                TAG,
                "Raw query='$query' count=${items.size} sample=${
                    items.take(5).joinToString(" | ") { item ->
                        val id = item.info?.endpoint?.videoId ?: "?"
                        val t = item.info?.name ?: "?"
                        val by = item.authors.orEmpty().mapNotNull { it.name }.joinToString("/")
                        "$id(omv=${item.isOfficialMusicVideo},dur=${item.durationText ?: "?"},by=$by,title='$t')"
                    }
                }"
            )

            val ranked = items
                .asSequence()
                .mapNotNull { item ->
                    val id = item.info?.endpoint?.videoId?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    if (id == excludeVideoId || id in probedIds) return@mapNotNull null
                    val match = scoreCandidate(
                        id = id,
                        item = item,
                        requestedCombined = requestedCombined,
                        normalizedCleanTitle = normalizedCleanTitle,
                        titleTokens = titleTokens,
                        artistParts = artistParts,
                        expectedDurationMs = expectedDurationMs
                    ) ?: return@mapNotNull null
                    if (match.score < MIN_MATCH_SCORE) return@mapNotNull null
                    match
                }
                .distinctBy { it.id }
                .sortedByDescending { it.score }
                .toList()

            Log.d(
                TAG,
                "Query='$query' ranked=${ranked.size} top=${
                    ranked.take(3).joinToString(" | ") { it.debugLabel }
                }"
            )

            var queryProbes = 0
            for (candidate in ranked) {
                if (probedCount >= MAX_CANDIDATES_TO_PROBE || queryProbes >= MAX_PROBES_PER_QUERY) break
                if (bestAdaptiveId != null && candidate.score <= bestAdaptiveScore) break
                if (bestAdaptiveId == null && bestMuxedId != null && candidate.score <= bestMuxedScore) continue

                probedIds.add(candidate.id)
                probedCount++
                queryProbes++

                when (probePlayability(candidate.id)) {
                    Playability.ADAPTIVE -> {
                        if (candidate.score > bestAdaptiveScore) {
                            bestAdaptiveId = candidate.id
                            bestAdaptiveScore = candidate.score
                            Log.d(TAG, "New best adaptive ${candidate.debugLabel}")
                            if (!candidate.hasVariantMismatch && candidate.score >= STRONG_MATCH_SCORE) {
                                return candidate.id
                            }
                        }
                    }
                    Playability.MUXED_ONLY -> {
                        if (candidate.score > bestMuxedScore) {
                            bestMuxedId = candidate.id
                            bestMuxedScore = candidate.score
                            Log.d(TAG, "New best muxed ${candidate.debugLabel}")
                        }
                    }
                    Playability.NETWORK_ERROR -> hadNetworkFailure = true
                    Playability.UNPLAYABLE -> Unit
                }
            }

            if (probedCount >= MAX_CANDIDATES_TO_PROBE) break
        }

        if (bestAdaptiveId != null) {
            return bestAdaptiveId
        }
        if (bestMuxedId != null) {
            return bestMuxedId
        }
        if (!anySearchSucceeded || hadNetworkFailure) {
            throw IOException("Failed to search or verify candidate videos")
        }
        Log.d(
            TAG,
            "No videos found for title='$title' artist='$artist' exclude='$excludeVideoId' " +
                    "expectedMs=$expectedDurationMs (probed=$probedCount)"
        )
        throw IllegalStateException("No videos found")
    }

    private suspend fun probePlayability(videoId: String): Playability {
        val playerResult = withContext(Dispatchers.IO) {
            try {
                Innertube.player(PlayerBody(videoId = videoId), preferVideo = true)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Probe $videoId threw", t)
                null
            }
        } ?: return Playability.NETWORK_ERROR

        val body = playerResult.getOrNull() ?: run {
            Log.w(TAG, "Probe $videoId failed", playerResult.exceptionOrNull())
            return if (playerResult.isFailure) Playability.NETWORK_ERROR else Playability.UNPLAYABLE
        }
        val status = body.playabilityStatus?.status
        val sd = body.streamingData
        val hasAdaptive = !sd?.bestAdaptiveVideoFormat?.url.isNullOrBlank()
        val hasMuxed = !sd?.highestQualityMuxedVideoFormat?.url.isNullOrBlank()
        Log.d(TAG, "Probe $videoId -> status=$status adaptive=$hasAdaptive muxed=$hasMuxed")

        if (status != "OK" || sd == null) return Playability.UNPLAYABLE
        return when {
            hasAdaptive -> Playability.ADAPTIVE
            hasMuxed -> Playability.MUXED_ONLY
            else -> Playability.UNPLAYABLE
        }
    }

    private suspend fun searchVideos(query: String): List<Innertube.VideoItem>? {
        val result = withContext(Dispatchers.IO) {
            try {
                Innertube.searchPage(
                    query = query,
                    params = Innertube.SearchFilter.Video.value,
                    fromMusicShelfRendererContent = Innertube.VideoItem::from
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Search threw for '$query'", t)
                null
            }
        } ?: return null
        if (result.isFailure) {
            Log.w(TAG, "Search failed for '$query'", result.exceptionOrNull())
            return null
        }
        return result.getOrNull()?.items.orEmpty()
    }

    private fun scoreCandidate(
        id: String,
        item: Innertube.VideoItem,
        requestedCombined: String,
        normalizedCleanTitle: String,
        titleTokens: List<String>,
        artistParts: List<String>,
        expectedDurationMs: Long?
    ): CandidateMatch? {
        val rawCandidateTitle = item.info?.name.orEmpty()
        val normalizedCandidateTitle = normalizeText(rawCandidateTitle)
        if (normalizedCandidateTitle.isBlank()) return null

        val candidateWithoutSubs = normalizeText(rawCandidateTitle.replace(subtitleNoiseRegex, " "))

        val candidateDurationMs = parseDurationMs(item.durationText)
        if (expectedDurationMs != null && expectedDurationMs > 0L && candidateDurationMs != null) {
            if (candidateDurationMs < 45_000L && expectedDurationMs > 90_000L) return null
            if (candidateDurationMs > expectedDurationMs + 240_000L) return null
        }

        // Artist check first: hard-reject unrelated songs that only share the title
        val authorNames = item.authors.orEmpty().mapNotNull { it.name?.trim()?.takeIf(String::isNotBlank) }
        var exactAuthorMatch = false
        var partialAuthorMatch = false
        var artistInTitle = false

        if (artistParts.isNotEmpty()) {
            val candidateTitleVariants = expandConjunctionVariants(rawCandidateTitle)
            for (rawAuthor in authorNames) {
                val cleanedRawAuthor = rawAuthor.replace(topicSuffixRegex, "").replace(channelSuffixRegex, "")
                val authorVariants = expandConjunctionVariants(cleanedRawAuthor)
                if (authorVariants.isEmpty()) continue
                if (authorVariants.any { it in artistParts }) {
                    exactAuthorMatch = true
                    break
                }
                if (authorVariants.any { author ->
                        artistParts.any { part ->
                            part.length >= 2 && (
                                    containsPhraseOrCjk(author, part) ||
                                            containsPhraseOrCjk(part, author)
                                    )
                        }
                    }
                ) {
                    partialAuthorMatch = true
                }
            }
            artistInTitle = candidateTitleVariants.any { titleVariant ->
                artistParts.any { it.length >= 2 && containsPhraseOrCjk(titleVariant, it) }
            }

            if (!exactAuthorMatch && !partialAuthorMatch && !artistInTitle) {
                return null
            }
        }

        val matchedAuthorChannel = exactAuthorMatch || partialAuthorMatch
        var score = 0

        // Title overlap (required)
        val matchedTokens = titleTokens.count { token ->
            containsPhraseOrCjk(normalizedCandidateTitle, token)
        }
        if (titleTokens.isNotEmpty() && matchedTokens == 0) return null
        if (titleTokens.isNotEmpty()) {
            val ratio = matchedTokens.toFloat() / titleTokens.size.toFloat()
            score += (ratio * 40f).toInt()
            if (containsPhraseOrCjk(normalizedCandidateTitle, normalizedCleanTitle)) {
                score += 15
            }
        }

        // Artist score
        when {
            exactAuthorMatch -> score += 55
            partialAuthorMatch -> score += 35
            artistInTitle -> score += 20
        }

        // Official MV / visualizer signals
        if (item.isOfficialMusicVideo) {
            score += 80
        }
        val lowerTitle = rawCandidateTitle.lowercase()
        when {
            lowerTitle.contains("official music video") ||
                    lowerTitle.contains("official m/v") ||
                    lowerTitle.contains("official mv") ||
                    lowerTitle.contains("official video") ||
                    lowerTitle.contains("m/v") -> score += 35
            containsPhrase(normalizedCandidateTitle, "music video") ||
                    containsPhrase(normalizedCandidateTitle, "mv") -> score += 20
            containsPhrase(normalizedCandidateTitle, "visualizer") -> score += 10
        }

        // Penalize Topic (Art Track) channels heavily
        if (authorNames.any { topicSuffixRegex.containsMatchIn(it) }) {
            score -= 120
        }

        // Penalize unrequested language versions, featured artists, and edits/remixes
        var hasVariantMismatch = false

        val hasUnrequestedLangPhrase = languageVariantPhrases.any { phrase ->
            !containsPhrase(requestedCombined, phrase) &&
                    containsPhrase(candidateWithoutSubs, phrase)
        }
        if (hasUnrequestedLangPhrase) {
            score -= 100
            hasVariantMismatch = true
        } else if (languageSingleTerms.any { term ->
                !containsPhrase(requestedCombined, term) &&
                        containsPhrase(candidateWithoutSubs, term)
            }
        ) {
            score -= 75
            hasVariantMismatch = true
        }

        if (hasUnrequestedFeaturedArtist(rawCandidateTitle, requestedCombined)) {
            score -= 35
            hasVariantMismatch = true
        }

        if (versionModifierTerms.any { term ->
                !containsPhrase(requestedCombined, term) &&
                        containsPhrase(candidateWithoutSubs, term)
            }
        ) {
            score -= 65
            hasVariantMismatch = true
        }

        // Lyric videos: keep artist/label uploads competitive against wrong variants
        val isLyricUpload = containsPhrase(normalizedCandidateTitle, "lyric") ||
                containsPhrase(normalizedCandidateTitle, "lyrics")
        if (isLyricUpload &&
            !containsPhrase(requestedCombined, "lyric") &&
            !containsPhrase(requestedCombined, "lyrics")
        ) {
            score -= if (matchedAuthorChannel) 20 else 40
        }

        // Penalize non-MV upload types unless requested
        for (term in strongPenaltyTerms) {
            if (!containsPhrase(requestedCombined, term) &&
                containsPhrase(normalizedCandidateTitle, term)
            ) {
                score -= 90
            }
        }
        for (term in mildPenaltyTerms) {
            if (!containsPhrase(requestedCombined, term) &&
                containsPhrase(normalizedCandidateTitle, term)
            ) {
                score -= 35
            }
        }

        // Duration proximity
        if (expectedDurationMs != null && expectedDurationMs > 0L && candidateDurationMs != null) {
            val diffMs = abs(candidateDurationMs - expectedDurationMs)
            score += when {
                diffMs <= 5_000L -> 25
                diffMs <= 15_000L -> 15
                diffMs <= 35_000L -> 5
                diffMs <= 120_000L -> 0
                else -> -15
            }
        }

        val label = "$id(score=$score,var=$hasVariantMismatch,dur=${item.durationText ?: "?"}," +
                "by=${authorNames.joinToString("/").ifBlank { "?" }},title='$rawCandidateTitle')"
        return CandidateMatch(id = id, score = score, hasVariantMismatch = hasVariantMismatch, debugLabel = label)
    }

    private fun hasUnrequestedFeaturedArtist(rawCandidateTitle: String, requestedCombined: String): Boolean {
        val rawMatches = candidateFeatRegex.findAll(rawCandidateTitle) +
                parenWithRegex.findAll(rawCandidateTitle)
        for (match in rawMatches) {
            val segment = match.groupValues.getOrNull(1) ?: continue
            val featuredParts = segment.split(artistSplitRegex)
                .map { normalizeText(it.replace(trailingOfGroupRegex, "")) }
                .filter { it.length >= 2 }
            if (featuredParts.any { !containsPhraseOrCjk(requestedCombined, it) }) {
                return true
            }
        }
        return false
    }

    private fun cleanQueryTitle(raw: String): String {
        val stripped = raw
            .replace(noiseTagRegex, " ")
            .replace(trailingDashNoiseRegex, " ")
        return stripped.replace("-", " ").replace(multiSpaceRegex, " ").trim()
            .ifBlank { raw.replace("-", " ").replace(multiSpaceRegex, " ").trim() }
    }

    private fun extractPrimaryArtist(rawArtist: String): String {
        return rawArtist.replace(parenGroupRegex, " ")
            .split(artistSplitRegex)
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
    }

    private fun extractArtistParts(rawArtist: String): List<String> {
        if (rawArtist.isBlank()) return emptyList()
        val withoutParens = rawArtist.replace(parenGroupRegex, " ")
        val parenContents = parenGroupRegex.findAll(rawArtist).map { it.groupValues[1] }.toList()
        val rawPieces = listOf(rawArtist) +
                withoutParens.split(artistSplitRegex) +
                parenContents.flatMap { it.split(artistSplitRegex) }
        return rawPieces
            .flatMap(::expandConjunctionVariants)
            .filter { it.isNotBlank() && it !in ignoredArtistAliases }
            .distinct()
    }

    private fun expandConjunctionVariants(value: String): List<String> {
        val base = normalizeText(value)
        val withAnd = normalizeText(value.replace(conjunctionSymbolRegex, " and "))
        return listOf(base, withAnd).filter { it.isNotBlank() }.distinct()
    }

    private fun normalizeText(value: String): String {
        val mergedNumbers = value.replace(digitSeparatorRegex, "")
        val strippedAccents = Normalizer.normalize(mergedNumbers, Normalizer.Form.NFD)
            .replace(combiningMarksRegex, "")
            .let { Normalizer.normalize(it, Normalizer.Form.NFC) }
        return strippedAccents.lowercase()
            .replace(nonAlnumRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    private fun containsPhrase(normalizedHaystack: String, normalizedNeedle: String): Boolean {
        if (normalizedHaystack.isBlank() || normalizedNeedle.isBlank()) return false
        return " $normalizedHaystack ".contains(" $normalizedNeedle ")
    }

    private fun containsPhraseOrCjk(normalizedHaystack: String, normalizedNeedle: String): Boolean {
        if (containsPhrase(normalizedHaystack, normalizedNeedle)) return true
        return normalizedNeedle.length >= 2 &&
                cjkRegex.containsMatchIn(normalizedNeedle) &&
                normalizedHaystack.contains(normalizedNeedle)
    }

    private fun parseDurationMs(durationText: String?): Long? {
        val parts = durationText?.trim()?.split(":")?.map { it.toLongOrNull() ?: return null }
            ?: return null
        return when (parts.size) {
            2 -> (parts[0] * 60L + parts[1]) * 1000L
            3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L
            else -> null
        }
    }
}