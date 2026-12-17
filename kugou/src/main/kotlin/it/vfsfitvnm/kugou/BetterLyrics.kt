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

object BetterLyrics {
    private const val WORD_JOINER = "\u2060"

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

    private val PTagRegex = Regex(
        """<p\b[^>]*\bbegin=["']([^"']+)["'][^>]*>(.*?)</p>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val LeafSpanRegex = Regex(
        """<span\b([^>]*)\bbegin=["']([^"']+)["']([^>]*)>((?:(?!<span\b).)*?)</span>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val SpanTagTokenRegex = Regex("""</?span\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val HtmlTagRegex = Regex("""<[^>]+>""")
    private val NumericEntityRegex = Regex("""&#(x?[0-9a-fA-F]+);""")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client by lazy {
        HttpClient(OkHttp) {
            BrowserUserAgent()
            expectSuccess = false
            install(HttpTimeout) {
                connectTimeoutMillis = 5.seconds.inWholeMilliseconds
                requestTimeoutMillis = 7.seconds.inWholeMilliseconds
                socketTimeoutMillis = 7.seconds.inWholeMilliseconds
            }
            defaultRequest {
                url("https://lyrics-api.boidu.dev")
                accept(ContentType.Application.Json)
            }
        }
    }

    @Serializable
    private data class BetterLyricsResponse(
        val ttml: String? = null,
        val lyrics: String? = null,
        val syncedLyrics: String? = null,
        val plainLyrics: String? = null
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

    private suspend fun queryGetLyrics(
        title: String,
        artist: String,
        durationSec: Long?
    ): BetterLyricsResponse? {
        if (title.isBlank() || artist.isBlank()) return null

        return safeCall {
            val response = client.get("/getLyrics") {
                parameter("s", title)
                parameter("a", artist)
                if (durationSec != null && durationSec > 0L) {
                    parameter("d", durationSec)
                }
            }
            if (!response.status.isSuccess()) return@safeCall null

            val rawBody = response.bodyAsText().trim()
            if (rawBody.isEmpty()) return@safeCall null

            if (rawBody.startsWith("<")) {
                BetterLyricsResponse(ttml = rawBody)
            } else {
                json.decodeFromString<BetterLyricsResponse>(rawBody)
            }
        }
    }

    private suspend fun fetchBestResponse(
        artist: String,
        title: String,
        durationSec: Long
    ): BetterLyricsResponse? {
        val cleanedArtist = cleanArtist(artist)
        val cleanedTitle = cleanTitle(title)
        val hasCleanedVariant = cleanedArtist != artist || cleanedTitle != title

        queryGetLyrics(title, artist, durationSec.takeIf { it > 0L })
            ?.takeIf { it.hasAnyLyrics() }
            ?.let { return it }

        if (hasCleanedVariant) {
            queryGetLyrics(cleanedTitle, cleanedArtist, durationSec.takeIf { it > 0L })
                ?.takeIf { it.hasAnyLyrics() }
                ?.let { return it }
        }

        if (durationSec > 0L) {
            queryGetLyrics(cleanedTitle, cleanedArtist, null)
                ?.takeIf { it.hasAnyLyrics() }
                ?.let { return it }

            if (hasCleanedVariant) {
                queryGetLyrics(title, artist, null)
                    ?.takeIf { it.hasAnyLyrics() }
                    ?.let { return it }
            }
        }

        return null
    }

    private fun BetterLyricsResponse.hasAnyLyrics(): Boolean =
        !ttml.isNullOrBlank() ||
                !syncedLyrics.isNullOrBlank() ||
                !lyrics.isNullOrBlank() ||
                !plainLyrics.isNullOrBlank()

    private fun BetterLyricsResponse.extractWordSynced(): String? {
        if (!ttml.isNullOrBlank()) {
            val parsed = parseTtmlToLrc(ttml)
            if (LrcLib.isSyncedValid(parsed) && hasWordTimestamps(parsed)) return parsed
        }
        return syncedLyrics?.takeIf { LrcLib.isSyncedValid(it) && hasWordTimestamps(it) }
            ?: lyrics?.takeIf { LrcLib.isSyncedValid(it) && hasWordTimestamps(it) }
    }

    private fun BetterLyricsResponse.extractBestSynced(): String? {
        extractWordSynced()?.let { return it }
        if (!ttml.isNullOrBlank()) {
            val parsed = parseTtmlToLrc(ttml)
            if (LrcLib.isSyncedValid(parsed)) return parsed
        }
        return syncedLyrics?.takeIf { LrcLib.isSyncedValid(it) }
            ?: lyrics?.takeIf { LrcLib.isSyncedValid(it) }
    }

    private fun BetterLyricsResponse.extractPlain(): String? =
        lyrics?.takeIf { it.isNotBlank() && !LrcLib.isSyncedValid(it) }
            ?: plainLyrics?.takeIf { it.isNotBlank() }

    suspend fun lyrics(artist: String, title: String, duration: Long): KuGou.Lyrics? {
        val response = fetchBestResponse(artist, title, duration) ?: return null
        val text = response.extractBestSynced() ?: response.extractPlain()
        return text?.let { KuGou.Lyrics(it) }
    }

    suspend fun wordByWordLyrics(artist: String, title: String, duration: Long): KuGou.Lyrics? {
        val response = fetchBestResponse(artist, title, duration) ?: return null
        val text = response.extractWordSynced() ?: response.extractBestSynced()
        return text?.let { KuGou.Lyrics(it) }
    }

    private fun decodeXmlEntities(text: String): String =
        text.replace("&amp;", "&")
            .replace("&apos;", "'")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(NumericEntityRegex) { match ->
                val raw = match.groupValues[1]
                val codePoint = if (raw.startsWith("x", ignoreCase = true)) {
                    raw.drop(1).toIntOrNull(16)
                } else {
                    raw.toIntOrNull(10)
                }
                if (codePoint != null && Character.isValidCodePoint(codePoint)) {
                    String(Character.toChars(codePoint))
                } else {
                    match.value
                }
            }

    private fun String.hasBgRole(): Boolean =
        contains("x-bg", ignoreCase = true) ||
                contains("role=\"bg\"", ignoreCase = true) ||
                contains("role='bg'", ignoreCase = true) ||
                contains("role=\"background\"", ignoreCase = true) ||
                contains("role='background'", ignoreCase = true)

    private fun isInsideBgWrapper(prefix: String): Boolean {
        val bgStack = ArrayDeque<Boolean>()
        for (tagMatch in SpanTagTokenRegex.findAll(prefix)) {
            val tag = tagMatch.value
            if (tag.startsWith("</")) {
                if (bgStack.isNotEmpty()) bgStack.removeLast()
            } else if (!tag.endsWith("/>")) {
                bgStack.addLast(tag.hasBgRole())
            }
        }
        return bgStack.any { it }
    }

    private fun hasIntentionalWordSpace(betweenText: String): Boolean {
        if (betweenText.isEmpty()) return false
        val hasNewline = '\n' in betweenText || '\r' in betweenText
        return if (!hasNewline) {
            betweenText.any { it.isWhitespace() }
        } else {
            val beforeNewline = betweenText.substringBefore('\n').substringBefore('\r')
            beforeNewline.any { it == ' ' || it == '\t' }
        }
    }

    fun parseTtmlToLrc(ttmlXml: String): String {
        if (!ttmlXml.contains("<p", ignoreCase = true) && !ttmlXml.contains("<span", ignoreCase = true)) {
            return ttmlXml
        }
        val sb = StringBuilder()

        for (pMatch in PTagRegex.findAll(ttmlXml)) {
            val lineStartStr = pMatch.groupValues[1]
            val lineStartMs = parseTtmlTime(lineStartStr) ?: continue
            val innerContent = pMatch.groupValues[2]

            val spanMatches = LeafSpanRegex.findAll(innerContent).toList()
            val parsedSpans = spanMatches.map { spanMatch ->
                val attrs = "${spanMatch.groupValues[1]} ${spanMatch.groupValues[3]}"
                val wStartMs = parseTtmlTime(spanMatch.groupValues[2]) ?: lineStartMs
                val rawDecoded = decodeXmlEntities(spanMatch.groupValues[4].replace(HtmlTagRegex, ""))
                val isBg = attrs.hasBgRole() ||
                        isInsideBgWrapper(innerContent.substring(0, spanMatch.range.first))
                Triple(wStartMs, rawDecoded, isBg)
            }

            val wordList = mutableListOf<Pair<Long, String>>()
            var inBgGroup = false

            for (i in parsedSpans.indices) {
                val [wStartMs, rawDecoded, isBg] = parsedSpans[i]
                val trimmedWord = rawDecoded.trim()
                if (trimmedWord.isEmpty()) continue

                val nextSpan = parsedSpans.getOrNull(i + 1)
                val betweenText = if (i < spanMatches.lastIndex) {
                    innerContent
                        .substring(spanMatches[i].range.last + 1, spanMatches[i + 1].range.first)
                        .replace(HtmlTagRegex, "")
                } else {
                    ""
                }

                val endsWord = (i == parsedSpans.lastIndex) ||
                        rawDecoded.last().isWhitespace() ||
                        (nextSpan?.second?.firstOrNull()?.isWhitespace() == true) ||
                        hasIntentionalWordSpace(betweenText)

                var displayToken = trimmedWord
                if (isBg && !inBgGroup && !displayToken.startsWith("(")) {
                    displayToken = "($displayToken"
                    inBgGroup = true
                }
                val nextIsBg = nextSpan?.third == true
                if (inBgGroup && (!nextIsBg || i == parsedSpans.lastIndex)) {
                    if (!displayToken.endsWith(")")) {
                        displayToken = "$displayToken)"
                    }
                    inBgGroup = false
                }

                val finalToken = if (!endsWord) "$displayToken$WORD_JOINER" else displayToken
                wordList.add(wStartMs to finalToken)
            }

            if (wordList.isNotEmpty()) {
                val lineStr = formatLrcLine(lineStartMs, wordList)
                if (lineStr.isNotBlank()) {
                    sb.append(lineStr).append('\n')
                }
            } else {
                val cleanLineText = decodeXmlEntities(innerContent.replace(HtmlTagRegex, "")).trim()
                if (cleanLineText.isNotEmpty()) {
                    val safeStart = lineStartMs.coerceAtLeast(0L)
                    val min = safeStart / 60_000L
                    val sec = (safeStart % 60_000L) / 1_000L
                    val cs = (safeStart % 1_000L) / 10L
                    val timeHeader = String.format(Locale.US, "[%02d:%02d.%02d]", min, sec, cs)
                    sb.append(timeHeader).append(' ').append(cleanLineText).append('\n')
                }
            }
        }
        return sb.toString().trimEnd().ifBlank { ttmlXml }
    }

    private fun formatLrcLine(lineStartMs: Long, words: List<Pair<Long, String>>): String {
        val safeLineStart = lineStartMs.coerceAtLeast(0L)
        val min = safeLineStart / 60_000L
        val sec = (safeLineStart % 60_000L) / 1_000L
        val cs = (safeLineStart % 1_000L) / 10L
        val timeHeader = String.format(Locale.US, "[%02d:%02d.%02d]", min, sec, cs)

        val wordStr = words.joinToString(" ") { [wTime, wText] ->
            val safeWordTime = wTime.coerceAtLeast(0L)
            val wMin = safeWordTime / 60_000L
            val wSec = (safeWordTime % 60_000L) / 1_000L
            val wCs = (safeWordTime % 1_000L) / 10L
            val wTag = String.format(Locale.US, "<%02d:%02d.%02d>", wMin, wSec, wCs)
            "$wTag$wText"
        }
        return "$timeHeader $wordStr"
    }

    private fun parseTtmlTime(timeStr: String): Long? {
        val rawTrimmed = timeStr.trim()
        if (rawTrimmed.isEmpty()) return null

        val isExplicitMs = rawTrimmed.endsWith("ms", ignoreCase = true)
        val trimmed = rawTrimmed
            .removeSuffix("ms").removeSuffix("MS")
            .removeSuffix("s").removeSuffix("S")
            .trim()

        if (':' in trimmed) {
            val mainAndFrac = trimmed.split('.', ',', limit = 2)
            val colonParts = mainAndFrac[0].split(':')
            val ms = mainAndFrac.getOrNull(1)?.let { frac ->
                val digits = frac.takeWhile { it.isDigit() }
                when (digits.length) {
                    0 -> 0L
                    1 -> (digits.toLongOrNull() ?: 0L) * 100L
                    2 -> (digits.toLongOrNull() ?: 0L) * 10L
                    else -> digits.take(3).toLongOrNull() ?: 0L
                }
            } ?: 0L

            return when (colonParts.size) {
                3 -> {
                    val hours = colonParts[0].toLongOrNull() ?: return null
                    val min = colonParts[1].toLongOrNull() ?: return null
                    val sec = colonParts[2].toLongOrNull() ?: return null
                    hours * 3_600_000L + min * 60_000L + sec * 1_000L + ms
                }
                2 -> {
                    val min = colonParts[0].toLongOrNull() ?: return null
                    val sec = colonParts[1].toLongOrNull() ?: return null
                    min * 60_000L + sec * 1_000L + ms
                }
                else -> null
            }
        } else {
            val numeric = trimmed.toDoubleOrNull() ?: return null
            return if (isExplicitMs) numeric.toLong() else (numeric * 1000.0).toLong()
        }
    }
}
