package it.vfsfitvnm.kugou

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.BrowserUserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object LrcLib {
    private val client by lazy {
        HttpClient(OkHttp) {
            BrowserUserAgent()
            expectSuccess = true
            install(ContentNegotiation) {
                @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
                json(Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true })
            }
            defaultRequest {
                url("https://lrclib.net")
                contentType(ContentType.Application.Json)
            }
        }
    }

    @Serializable
    private data class LrcItem(
        val enhancedLyrics: String? = null,
        val syncedLyrics: String? = null,
        val plainLyrics: String? = null
    )

    suspend fun lyrics(artist: String, title: String, duration: Long): KuGou.Lyrics? {
        val response = runCatching {
            client.get("/api/get") {
                parameter("artist_name", artist)
                parameter("track_name", title)
                parameter("duration", duration)
            }.body<LrcItem>()
        }.getOrNull()

        val text = response?.enhancedLyrics ?: response?.syncedLyrics ?: response?.plainLyrics ?: run {
            val searchResults = runCatching {
                client.get("/api/search") {
                    parameter("q", "$artist $title")
                }.body<List<LrcItem>>()
            }.getOrNull()

            searchResults?.firstOrNull { !it.enhancedLyrics.isNullOrBlank() }?.enhancedLyrics
                ?: searchResults?.firstOrNull { !it.syncedLyrics.isNullOrBlank() }?.syncedLyrics
                ?: searchResults?.firstOrNull { !it.plainLyrics.isNullOrBlank() }?.plainLyrics
        }

        return text?.let { KuGou.Lyrics(it) }
    }
}
