package it.vfsfitvnm.kugou

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.BrowserUserAgent
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds

object LrcLib {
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

    private val client by lazy {
        HttpClient(OkHttp) {
            BrowserUserAgent()
            expectSuccess = true
            install(HttpTimeout) {
                connectTimeoutMillis = 4.seconds.inWholeMilliseconds
                requestTimeoutMillis = 6.seconds.inWholeMilliseconds
                socketTimeoutMillis = 6.seconds.inWholeMilliseconds
            }
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                    }
                )
            }
            defaultRequest {
                url("https://lrclib.net")
                accept(ContentType.Application.Json)
            }
        }
    }

    @Serializable
    private data class LrcItem(
        val id: Long? = null,
        val trackName: String? = null,
        val artistName: String? = null,
        val duration: Double? = null,
        val instrumental: Boolean? = null,
        val hasWordSync: Boolean? = null,
        val lyricsfile: String? = null,
        val enhancedLyrics: String? = null,
        val syncedLyrics: String? = null,
        val plainLyrics: String? = null
    )

    private suspend inline fun <T> safeGet(crossinline block: suspend () -> T?): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        null
    }

    fun isSyncedValid(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val lines = text.trim().lines()
        var nonZeroCount = 0
        var totalTimestamped = 0
        for (line in lines) {
            val trimmed = line.trimStart()
            if (!trimmed.startsWith('[')) continue
            val idx = trimmed.indexOf(']')
            if (idx in 1..12) {
                val timeStr = trimmed.substring(1, idx)
                val parts = timeStr.split(':', '.', ',')
                val min = parts.getOrNull(0)?.toLongOrNull() ?: continue
                val sec = parts.getOrNull(1)?.toLongOrNull() ?: continue
                totalTimestamped++
                if (min > 0L || sec > 0L) {
                    nonZeroCount++
                }
            }
        }
        return totalTimestamped > 0 && (totalTimestamped == 1 || nonZeroCount > 0)
    }

    private fun hasWordTimestamps(text: String?): Boolean =
        !text.isNullOrBlank() && InlineWordTagRegex.containsMatchIn(text)

    private fun cleanArtist(artist: String): String =
        artist.replace(TopicSuffixRegex, "").trim()

    private fun cleanTitle(title: String): String =
        title.replace(TitleNoiseRegex, "")
            .replace(FeatSuffixRegex, "")
            .trim()

    private fun LrcItem.extractWordSynced(): String? {
        if (hasWordSync == true && !lyricsfile.isNullOrBlank()) {
            val parsed = parseLyricsFileToLrc(lyricsfile)
            if (isSyncedValid(parsed)) return parsed
        }
        return enhancedLyrics?.takeIf { isSyncedValid(it) }
            ?: syncedLyrics?.takeIf { isSyncedValid(it) && hasWordTimestamps(it) }
    }

    private fun LrcItem.extractBestSynced(): String? =
        extractWordSynced()
            ?: syncedLyrics?.takeIf { isSyncedValid(it) }

    private fun scoreCandidate(
        item: LrcItem,
        targetDurationSec: Long,
        wantInstrumental: Boolean,
        preferWordSync: Boolean
    ): Int {
        var score = 0

        val isInst = item.instrumental == true
        if (isInst != wantInstrumental) {
            score -= 500
        }

        if (preferWordSync && item.extractWordSynced() != null) {
            score += 200
        }
        if (item.extractBestSynced() != null) {
            score += 120
        } else if (!item.plainLyrics.isNullOrBlank()) {
            score += 30
        } else {
            return Int.MIN_VALUE
        }

        val itemDuration = item.duration
        if (targetDurationSec > 0L && itemDuration != null && itemDuration > 0.0) {
            val diffSec = abs(itemDuration - targetDurationSec.toDouble())
            score += when {
                diffSec <= 2.0 -> 100
                diffSec <= 5.0 -> 75
                diffSec <= 10.0 -> 35
                diffSec <= 20.0 -> 0
                else -> -250
            }
        }

        return score
    }

    private suspend fun fetchExact(artist: String, title: String, durationSec: Long): LrcItem? {
        if (artist.isBlank() || title.isBlank() || durationSec <= 0L) return null
        return safeGet {
            client.get("/api/get") {
                parameter("artist_name", artist)
                parameter("track_name", title)
                parameter("duration", durationSec)
            }.body<LrcItem>()
        }
    }

    private suspend fun searchCandidates(artist: String, title: String): List<LrcItem> {
        val structured = if (artist.isNotBlank() && title.isNotBlank()) {
            safeGet {
                client.get("/api/search") {
                    parameter("track_name", title)
                    parameter("artist_name", artist)
                }.body<List<LrcItem>>()
            }.orEmpty()
        } else {
            emptyList()
        }

        if (structured.isNotEmpty()) return structured

        val query = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        if (query.isBlank()) return emptyList()

        return safeGet {
            client.get("/api/search") {
                parameter("q", query)
            }.body<List<LrcItem>>()
        }.orEmpty()
    }

    suspend fun lyrics(artist: String, title: String, duration: Long): KuGou.Lyrics? {
        val cleanedArtist = cleanArtist(artist)
        val cleanedTitle = cleanTitle(title)
        val wantInstrumental = title.contains("instrumental", ignoreCase = true)

        val exact = fetchExact(artist, title, duration)
            ?: if (cleanedArtist != artist || cleanedTitle != title) {
                fetchExact(cleanedArtist, cleanedTitle, duration)
            } else {
                null
            }

        exact?.extractBestSynced()?.let { return KuGou.Lyrics(it) }

        val candidates = buildList {
            if (exact != null) add(exact)
            addAll(searchCandidates(cleanedArtist, cleanedTitle))
            if (isEmpty() && (cleanedArtist != artist || cleanedTitle != title)) {
                addAll(searchCandidates(artist, title))
            }
        }

        val best = candidates
            .map { it to scoreCandidate(it, duration, wantInstrumental, preferWordSync = false) }
            .filter { it.second > Int.MIN_VALUE }
            .maxByOrNull { it.second }
            ?.first

        val resolved = best?.extractBestSynced()
            ?: best?.plainLyrics?.takeIf { it.isNotBlank() }
            ?: exact?.plainLyrics?.takeIf { it.isNotBlank() }

        return resolved?.let { KuGou.Lyrics(it) }
    }

    suspend fun wordByWordLyrics(artist: String, title: String, duration: Long): KuGou.Lyrics? {
        val cleanedArtist = cleanArtist(artist)
        val cleanedTitle = cleanTitle(title)
        val wantInstrumental = title.contains("instrumental", ignoreCase = true)

        val exact = fetchExact(artist, title, duration)
            ?: if (cleanedArtist != artist || cleanedTitle != title) {
                fetchExact(cleanedArtist, cleanedTitle, duration)
            } else {
                null
            }

        exact?.extractWordSynced()?.let { return KuGou.Lyrics(it) }

        val candidates = buildList {
            if (exact != null) add(exact)
            addAll(searchCandidates(cleanedArtist, cleanedTitle))
            if (isEmpty() && (cleanedArtist != artist || cleanedTitle != title)) {
                addAll(searchCandidates(artist, title))
            }
        }

        val best = candidates
            .map { it to scoreCandidate(it, duration, wantInstrumental, preferWordSync = true) }
            .filter { it.second > Int.MIN_VALUE }
            .maxByOrNull { it.second }
            ?.first

        val resolved = best?.extractWordSynced()
            ?: best?.extractBestSynced()
            ?: exact?.extractBestSynced()

        return resolved?.let { KuGou.Lyrics(it) }
    }

    private fun parseTimestampMs(raw: String): Long? {
        val cleaned = raw.trim().removeSuffix("ms").removeSuffix("s").trim()
        cleaned.toLongOrNull()?.let { return it }
        val asDouble = cleaned.toDoubleOrNull() ?: return null
        return if (asDouble < 10_000.0) (asDouble * 1000.0).toLong() else asDouble.toLong()
    }

    private fun parseLyricsFileToLrc(yamlText: String): String {
        val trimmedInput = yamlText.trim()
        if (trimmedInput.isEmpty()) return yamlText
        if (trimmedInput.startsWith('[') && isSyncedValid(trimmedInput)) return trimmedInput

        val sb = StringBuilder()
        val currentLineWords = mutableListOf<Pair<Long, String>>()
        var pendingStartMs: Long? = null
        var pendingText: String? = null

        fun commitPendingWord() {
            val wordText = pendingText
            if (!wordText.isNullOrEmpty()) {
                val fallbackTime = pendingStartMs ?: currentLineWords.lastOrNull()?.first ?: 0L
                currentLineWords.add(fallbackTime to wordText)
            }
            pendingStartMs = null
            pendingText = null
        }

        fun flushLine() {
            commitPendingWord()
            if (currentLineWords.isNotEmpty()) {
                val lineStart = currentLineWords.first().first
                val lineStr = formatLrcLine(lineStart, currentLineWords)
                if (lineStr.isNotBlank()) {
                    sb.append(lineStr).append('\n')
                }
                currentLineWords.clear()
            }
        }

        for (rawLine in trimmedInput.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith('#')) continue

            val isNewBullet = line.startsWith("- ")
            val body = if (isNewBullet) line.removePrefix("- ").trim() else line

            when {
                body == "lines:" || body == "words:" || body.startsWith("words:") -> {
                    flushLine()
                }
                body.startsWith("text:") -> {
                    if (isNewBullet || pendingText != null) {
                        commitPendingWord()
                    }
                    pendingText = body.substringAfter("text:")
                        .trim()
                        .removeSurrounding("\"")
                        .removeSurrounding("'")
                    if (pendingStartMs != null) {
                        commitPendingWord()
                    }
                }
                body.startsWith("start:") || body.startsWith("startTime:") -> {
                    if (isNewBullet || pendingStartMs != null) {
                        commitPendingWord()
                    }
                    pendingStartMs = parseTimestampMs(body.substringAfter(":")) ?: 0L
                    if (pendingText != null) {
                        commitPendingWord()
                    }
                }
            }
        }

        flushLine()
        return sb.toString().trimEnd().ifBlank { yamlText }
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
}
