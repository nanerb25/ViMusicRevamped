package it.vfsfitvnm.innertube

import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import it.vfsfitvnm.innertube.models.Context
import it.vfsfitvnm.innertube.models.applyContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * A visitor ID identifies this installation to YouTube. Sharing one hard-coded ID across every
 * installation can make Innertube treat unrelated app users as the same automated client.
 */
object VisitorData {
    const val FALLBACK = "CgtEUlRINDFjdm1YayjX1pSaBg%3D%3D"

    private const val SW_JS_DATA = "https://music.youtube.com/sw.js_data"
    private const val YOUTUBE_VISITOR_ID_URL = "https://www.youtube.com/youtubei/v1/visitor_id"
    private const val XSSI_PREFIX_LENGTH = 5
    private const val MIN_LENGTH = 20
    private val mutex = Mutex()
    private val ytMutex = Mutex()

    @Volatile
    private var current: String? = null

    @Volatile
    private var currentYouTube: String? = null

    /** Called after a newly minted ID is ready to be persisted by the application. */
    var onMinted: ((String) -> Unit)? = null

    /** Returns the saved ID for YouTube Music web endpoints, minting one once when needed. */
    suspend fun get(): String {
        current?.let { return it }

        return mutex.withLock {
            current ?: mint()?.also { visitorData ->
                current = visitorData
                Innertube.logger.info("Minted an installation-specific YouTube Music visitor ID")
                onMinted?.invoke(visitorData)
            } ?: FALLBACK
        }
    }

    /** Forces minting a fresh YouTube Music visitor ID and persisting it. */
    suspend fun refresh(): String = mutex.withLock {
        mint()?.also { visitorData ->
            current = visitorData
            Innertube.logger.info("Refreshed YouTube Music visitor ID")
            onMinted?.invoke(visitorData)
        } ?: current ?: FALLBACK
    }

    /**
     * Returns a visitor ID minted directly against www.youtube.com for mobile player clients
     * (ANDROID_VR, ANDROID, VISIONOS, IOS_PRODUCER) so googlevideo range requests do not 403.
     */
    suspend fun getYouTubeVisitorData(): String? {
        currentYouTube?.let { return it }

        return ytMutex.withLock {
            currentYouTube ?: mintYouTube()?.also { visitorData ->
                currentYouTube = visitorData
                Innertube.logger.info("Minted a YouTube player visitor ID")
            }
        }
    }

    /** Forces refreshing the www.youtube.com mobile player visitor ID. */
    suspend fun refreshYouTubeVisitorData(): String? = ytMutex.withLock {
        mintYouTube()?.also { visitorData ->
            currentYouTube = visitorData
            Innertube.logger.info("Refreshed YouTube player visitor ID")
        } ?: currentYouTube
    }

    /** Updates the cached YouTube player visitor ID from a /player responseContext if valid. */
    fun updateYouTubeVisitorData(visitorData: String?) {
        if (!visitorData.isNullOrBlank() && visitorData.startsWith("Cg") && visitorData.length > MIN_LENGTH) {
            currentYouTube = visitorData
        }
    }

    /** Returns the currently cached value without doing network work. */
    fun peek(): String = current ?: FALLBACK

    /** Restores the ID persisted by the application before API requests begin. */
    fun restore(visitorData: String?) {
        if (!visitorData.isNullOrBlank()) current = visitorData
    }

    private val JSON = Json {
        ignoreUnknownKeys = true
    }

    @Serializable
    private data class VisitorIdBody(
        val context: Context
    )

    private suspend fun mint(): String? = runCatching {
        val response = Innertube.client.get(SW_JS_DATA).bodyAsText()
        if (response.length <= XSSI_PREFIX_LENGTH) return@runCatching null
        JSON.parseToJsonElement(response.drop(XSSI_PREFIX_LENGTH)).findVisitorData()
    }.getOrElse {
        Innertube.logger.warn("Could not mint a YouTube Music visitor ID: ${it.message}")
        null
    }

    private suspend fun mintYouTube(): String? = runCatching {
        val ctx = Context.DefaultVisionOS
        val response = Innertube.client.post(YOUTUBE_VISITOR_ID_URL) {
            setBody(VisitorIdBody(context = ctx))
            applyContext(ctx)
        }.bodyAsText()
        val root = JSON.parseToJsonElement(response).jsonObject
        root["responseContext"]
            ?.jsonObject
            ?.get("visitorData")
            ?.jsonPrimitive
            ?.content
            ?.takeIf { it.startsWith("Cg") && it.length > MIN_LENGTH }
            ?: root.findVisitorData()
    }.getOrElse {
        Innertube.logger.warn("Could not mint a YouTube player visitor ID: ${it.message}")
        null
    }

    private fun JsonElement.findVisitorData(): String? = when (this) {
        is JsonArray -> firstNotNullOfOrNull { it.findVisitorData() }
        is JsonPrimitive -> content.takeIf {
            isString && it.startsWith("Cg") && it.length > MIN_LENGTH
        }
        else -> null
    }
}
