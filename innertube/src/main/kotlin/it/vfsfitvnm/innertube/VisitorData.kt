package it.vfsfitvnm.innertube

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * A visitor ID identifies this installation to YouTube. Sharing one hard-coded ID across every
 * installation can make Innertube treat unrelated app users as the same automated client.
 */
object VisitorData {
    const val FALLBACK = "CgtEUlRINDFjdm1YayjX1pSaBg%3D%3D"

    private const val SW_JS_DATA = "https://music.youtube.com/sw.js_data"
    private const val XSSI_PREFIX_LENGTH = 5
    private const val MIN_LENGTH = 20
    private val mutex = Mutex()

    @Volatile
    private var current: String? = null

    /** Called after a newly minted ID is ready to be persisted by the application. */
    var onMinted: ((String) -> Unit)? = null

    /** Returns the saved ID, minting one once when this installation does not have one yet. */
    suspend fun get(): String {
        current?.let { return it }

        return mutex.withLock {
            current ?: mint()?.also { visitorData ->
                current = visitorData
                Innertube.logger.info("Minted an installation-specific YouTube visitor ID")
                onMinted?.invoke(visitorData)
            } ?: FALLBACK
        }
    }

    /** Forces minting a fresh visitor ID and persisting it. */
    suspend fun refresh(): String = mutex.withLock {
        mint()?.also { visitorData ->
            current = visitorData
            Innertube.logger.info("Refreshed YouTube visitor ID")
            onMinted?.invoke(visitorData)
        } ?: current ?: FALLBACK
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

    private suspend fun mint(): String? = runCatching {
        val response = Innertube.client.get(SW_JS_DATA).bodyAsText()
        if (response.length <= XSSI_PREFIX_LENGTH) return@runCatching null
        JSON.parseToJsonElement(response.drop(XSSI_PREFIX_LENGTH)).findVisitorData()
    }.getOrElse {
        Innertube.logger.warn("Could not mint a YouTube visitor ID: ${it.message}")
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
