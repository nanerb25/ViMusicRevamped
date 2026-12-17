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
import kotlin.time.Duration.Companion.seconds

object KuGou {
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

    @JvmInline
    value class Lyrics(val value: String)

    data class LyricsResult(
        val lyrics: Lyrics,
        val provider: String = "KuGou (Line-Level)"
    )

    @Serializable
    private data class KuGouApiResponse(
        val lrc: String? = null,
        val syncedLyrics: String? = null,
        val lyrics: String? = null,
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

    private fun parseRawBody(rawBody: String): KuGouApiResponse? {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return null

        return if (trimmed.startsWith("[")) {
            KuGouApiResponse(syncedLyrics = trimmed)
        } else {
            runCatching { json.decodeFromString<KuGouApiResponse>(trimmed) }.getOrNull()
        }
    }

    private suspend fun queryKuGouLyrics(
        title: String,
        artist: String,
        durationSec: Long?
    ): KuGouApiResponse? {
        if (title.isBlank() || artist.isBlank()) return null

        return safeCall {
            val response = client.get("/kugou/getLyrics") {
                parameter("s", title)
                parameter("a", artist)
                if (durationSec != null && durationSec > 0L) {
                    parameter("d", durationSec)
                }
            }
            if (!response.status.isSuccess()) return@safeCall null
            parseRawBody(response.bodyAsText())
        }
    }

    private fun KuGouApiResponse.extractBestText(): String? {
        val synced = listOfNotNull(lrc, syncedLyrics, lyrics)
            .firstOrNull { LrcLib.isSyncedValid(it) }
        if (synced != null) return synced

        return listOfNotNull(lyrics, plainLyrics, lrc, syncedLyrics)
            .firstOrNull { it.isNotBlank() }
    }

    suspend fun lyrics(artist: String, title: String, duration: Long): Result<LyricsResult>? {
        val cleanedArtist = cleanArtist(artist)
        val cleanedTitle = cleanTitle(title)
        val hasCleanedVariant = cleanedArtist != artist || cleanedTitle != title
        val validDuration = duration.takeIf { it > 0L }

        val attempts = buildList {
            add(Triple(title, artist, validDuration))
            if (hasCleanedVariant) {
                add(Triple(cleanedTitle, cleanedArtist, validDuration))
            }
            if (validDuration != null) {
                add(Triple(cleanedTitle, cleanedArtist, null))
                if (hasCleanedVariant) {
                    add(Triple(title, artist, null))
                }
            }
        }

        for ([qTitle, qArtist, qDuration] in attempts) {
            val text = queryKuGouLyrics(qTitle, qArtist, qDuration)?.extractBestText()
            if (!text.isNullOrBlank()) {
                val providerLabel = if (LrcLib.isSyncedValid(text)) {
                    "KuGou (Line-Level)"
                } else {
                    "KuGou (Plain)"
                }
                return Result.success(LyricsResult(Lyrics(text), providerLabel))
            }
        }

        return null
    }

    @Suppress("UNUSED_PARAMETER")
    suspend fun wordByWordLyrics(artist: String, title: String, duration: Long): Result<LyricsResult>? =
        null
}
