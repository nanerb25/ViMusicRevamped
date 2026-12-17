package it.vfsfitvnm.kugou

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.BrowserUserAgent
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

object LyricsPlus {
    private const val WORD_JOINER = "\u2060"

    private val BaseUrls = listOf(
        "https://lyricsplus.prjktla.my.id",
        "https://lyricsplus.binimum.org",
        "https://lyricsplus.prjktla.workers.dev",
        "https://lyricsplus.atomix.one"
    )

    private val InlineWordTagRegex = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")
    private val TopicSuffixRegex = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val TitleNoiseRegex = Regex(
        """\s*(?:\[|\()(?:official\s*(?:music\s*)?(?:video|audio)|lyrics?|visualizer|hd|4k|mv|m/v|explicit|clean)(?:\]|\))""",
        RegexOption.IGNORE_CASE
    )
    private val FeatSuffixRegex = Regex(
        """\s*(?:\[|\()?(?:feat\.?|ft\.?)\s+[^)\x5D]+(?:\]|\))?""",
        RegexOption.IGNORE_CASE
    )

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client by lazy {
        HttpClient(OkHttp) {
            BrowserUserAgent()
            expectSuccess = false
            install(HttpTimeout) {
                connectTimeoutMillis = 4.seconds.inWholeMilliseconds
                requestTimeoutMillis = 6.seconds.inWholeMilliseconds
                socketTimeoutMillis = 6.seconds.inWholeMilliseconds
            }
            defaultRequest {
                accept(ContentType.Application.Json)
            }
        }
    }

    @Serializable
    private data class LyricsPlusResponse(
        val type: String? = null,
        val lyrics: List<LyricsPlusLine>? = null,
        val ttml: String? = null,
        val syncedLyrics: String? = null,
        val plainLyrics: String? = null
    )

    @Serializable
    private data class LyricsPlusLine(
        val time: Long = 0L,
        val duration: Long? = null,
        val text: String = "",
        val syllabus: List<LyricsPlusSyllable>? = null,
        val element: LyricsPlusElement? = null
    )

    @Serializable
    private data class LyricsPlusSyllable(
        val time: Long = 0L,
        val duration: Long? = null,
        val text: String = ""
    )

    @Serializable
    private data class LyricsPlusElement(
        val isBackground: Boolean? = null
    )

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T?): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        null
    }

    private fun cleanArtist(artist: String): String =
        artist.replace(TopicSuffixRegex, "").trim()

    private fun cleanTitle(title: String): String =
        title.replace(TitleNoiseRegex, "")
            .replace(FeatSuffixRegex, "")
            .trim()

    private fun hasWordTimestamps(text: String?): Boolean =
        !text.isNullOrBlank() && InlineWordTagRegex.containsMatchIn(text)

    private suspend fun queryMirror(
        baseUrl: String,
        title: String,
        artist: String,
        durationSec: Long?
    ): LyricsPlusResponse? {
        if (title.isBlank() || artist.isBlank()) return null

        return safeCall {
            val response = client.get("$baseUrl/v2/lyrics/get") {
                parameter("title", title)
                parameter("artist", artist)
                if (durationSec != null && durationSec > 0L) {
                    parameter("duration", durationSec)
                }
                parameter("source", "apple,lyricsplus,musixmatch-word,musixmatch,spotify")
            }
            if (!response.status.isSuccess()) return@safeCall null

            val rawBody = response.bodyAsText().trim()
            if (rawBody.isEmpty()) return@safeCall null

            if (rawBody.startsWith("<")) {
                LyricsPlusResponse(ttml = rawBody)
            } else {
                json.decodeFromString<LyricsPlusResponse>(rawBody)
            }
        }
    }

    private suspend fun fetchFromMirrors(
        artist: String,
        title: String,
        durationSec: Long,
        preferWordSync: Boolean
    ): LyricsPlusResponse? {
        val cleanedArtist = cleanArtist(artist)
        val cleanedTitle = cleanTitle(title)
        val hasCleanedVariant = cleanedArtist != artist || cleanedTitle != title
        val validDuration = durationSec.takeIf { it > 0L }

        val attempts = buildList {
            add(Triple(cleanedTitle, cleanedArtist, validDuration))
            if (hasCleanedVariant) {
                add(Triple(title, artist, validDuration))
            }
            if (validDuration != null) {
                add(Triple(cleanedTitle, cleanedArtist, null))
            }
        }

        var fallbackSynced: LyricsPlusResponse? = null
        var fallbackAny: LyricsPlusResponse? = null

        for ([qTitle, qArtist, qDuration] in attempts) {
            for (baseUrl in BaseUrls) {
                val res = queryMirror(baseUrl, qTitle, qArtist, qDuration) ?: continue
                if (!res.hasAnyLyrics()) continue

                if (preferWordSync && res.extractWordSynced() != null) return res
                if (!preferWordSync && res.extractBestSynced() != null) return res

                if (fallbackSynced == null && res.extractBestSynced() != null) {
                    fallbackSynced = res
                }
                if (fallbackAny == null) {
                    fallbackAny = res
                }
                break
            }
        }

        return fallbackSynced ?: fallbackAny
    }

    private fun LyricsPlusResponse.hasAnyLyrics(): Boolean =
        !lyrics.isNullOrEmpty() ||
                !ttml.isNullOrBlank() ||
                !syncedLyrics.isNullOrBlank() ||
                !plainLyrics.isNullOrBlank()

    private fun LyricsPlusResponse.convertLinesToLrc(wordLevelOnly: Boolean): String? {
        val lines = lyrics ?: return null
        if (lines.isEmpty()) return null

        val isStaticType = type.equals("STATIC", ignoreCase = true) ||
                type.equals("PLAIN", ignoreCase = true)
        if (isStaticType) return null

        val sb = StringBuilder()
        var hasAnyWordSyllables = false

        for (line in lines) {
            val isBg = line.element?.isBackground == true
            val syllables = line.syllabus.orEmpty().filter { it.text.isNotBlank() }

            if (syllables.isNotEmpty()) {
                hasAnyWordSyllables = true
                val lineStartMs = (line.time.takeIf { it > 0L } ?: syllables.first().time).coerceAtLeast(0L)
                val timeHeader = formatBracketTag(lineStartMs)

                val referenceLine = line.text.trim()
                var searchCursor = 0
                val usesTrailingSpaces = syllables.any {
                    it.text.first().isWhitespace() || it.text.last().isWhitespace()
                }

                val words = syllables.mapIndexed { index, syl ->
                    val raw = syl.text
                    val trimmed = raw.trim()

                    val endsWord = if (index == syllables.lastIndex) {
                        true
                    } else if (referenceLine.isNotEmpty()) {
                        val matchIdx = referenceLine.indexOf(trimmed, startIndex = searchCursor)
                        if (matchIdx >= 0) {
                            val afterIdx = matchIdx + trimmed.length
                            searchCursor = afterIdx
                            afterIdx >= referenceLine.length || referenceLine[afterIdx].isWhitespace()
                        } else {
                            !usesTrailingSpaces ||
                                    raw.last().isWhitespace() ||
                                    syllables[index + 1].text.first().isWhitespace()
                        }
                    } else {
                        !usesTrailingSpaces ||
                                raw.last().isWhitespace() ||
                                syllables[index + 1].text.first().isWhitespace()
                    }

                    val decorated = when {
                        !isBg -> trimmed
                        syllables.size == 1 -> "($trimmed)"
                        index == 0 -> "($trimmed"
                        index == syllables.lastIndex -> "$trimmed)"
                        else -> trimmed
                    }
                    val tokenWithBoundary = if (!endsWord) "$decorated$WORD_JOINER" else decorated
                    val wTag = formatAngleTag(syl.time.coerceAtLeast(0L))
                    "$wTag$tokenWithBoundary"
                }
                sb.append(timeHeader).append(' ').append(words.joinToString(" ")).append('\n')
            } else if (!wordLevelOnly && line.text.isNotBlank()) {
                val cleanText = line.text.trim()
                val finalText = if (isBg && !cleanText.startsWith("(")) "($cleanText)" else cleanText
                val timeHeader = formatBracketTag(line.time.coerceAtLeast(0L))
                sb.append(timeHeader).append(' ').append(finalText).append('\n')
            }
        }

        if (wordLevelOnly && !hasAnyWordSyllables) return null

        return sb.toString().trimEnd().takeIf { LrcLib.isSyncedValid(it) }
    }

    private fun LyricsPlusResponse.extractWordSynced(): String? {
        convertLinesToLrc(wordLevelOnly = true)?.let { return it }
        if (!ttml.isNullOrBlank()) {
            val parsed = BetterLyrics.parseTtmlToLrc(ttml)
            if (LrcLib.isSyncedValid(parsed) && hasWordTimestamps(parsed)) return parsed
        }
        return syncedLyrics?.takeIf { LrcLib.isSyncedValid(it) && hasWordTimestamps(it) }
    }

    private fun LyricsPlusResponse.extractBestSynced(): String? {
        extractWordSynced()?.let { return it }
        convertLinesToLrc(wordLevelOnly = false)?.let { return it }
        if (!ttml.isNullOrBlank()) {
            val parsed = BetterLyrics.parseTtmlToLrc(ttml)
            if (LrcLib.isSyncedValid(parsed)) return parsed
        }
        return syncedLyrics?.takeIf { LrcLib.isSyncedValid(it) }
    }

    private fun LyricsPlusResponse.extractPlain(): String? =
        plainLyrics?.takeIf { it.isNotBlank() }
            ?: lyrics?.mapNotNull { it.text.trim().takeIf(String::isNotEmpty) }
                ?.takeIf { it.isNotEmpty() }
                ?.joinToString("\n")

    suspend fun lyrics(artist: String, title: String, duration: Long): KuGou.Lyrics? {
        val response = fetchFromMirrors(artist, title, duration, preferWordSync = false) ?: return null
        val text = response.extractBestSynced() ?: response.extractPlain()
        return text?.let { KuGou.Lyrics(it) }
    }

    suspend fun wordByWordLyrics(artist: String, title: String, duration: Long): KuGou.Lyrics? {
        val response = fetchFromMirrors(artist, title, duration, preferWordSync = true) ?: return null
        val text = response.extractWordSynced() ?: response.extractBestSynced()
        return text?.let { KuGou.Lyrics(it) }
    }

    private fun formatBracketTag(timeMs: Long): String {
        val min = timeMs / 60_000L
        val sec = (timeMs % 60_000L) / 1_000L
        val cs = (timeMs % 1_000L) / 10L
        return String.format(Locale.US, "[%02d:%02d.%02d]", min, sec, cs)
    }

    private fun formatAngleTag(timeMs: Long): String {
        val min = timeMs / 60_000L
        val sec = (timeMs % 60_000L) / 1_000L
        val cs = (timeMs % 1_000L) / 10L
        return String.format(Locale.US, "<%02d:%02d.%02d>", min, sec, cs)
    }
}
