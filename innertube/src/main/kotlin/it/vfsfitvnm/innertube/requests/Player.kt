package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.Context
import it.vfsfitvnm.innertube.models.PlayerResponse
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.bodies.PlayerBody
import it.vfsfitvnm.innertube.models.streamHeaders
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable
import java.util.concurrent.ConcurrentHashMap

private const val PLAYBACK_CLIENT_FAILURE_TTL_MS = 5 * 60 * 1000L

// Keep failures per video and client. A video may have several bad client URLs in a row; storing
// only the most recent one would make retries alternate between already-failed clients.
private val recentlyFailedPlaybackClients =
    ConcurrentHashMap<String, ConcurrentHashMap<String, Long>>()

@Suppress("UnusedReceiverParameter")
fun Innertube.markPlaybackFailure(videoId: String, clientKey: String) {
    val failures = recentlyFailedPlaybackClients.getOrPut(videoId) { ConcurrentHashMap() }
    failures[clientKey] = System.currentTimeMillis()
}

private fun failedPlaybackClients(videoId: String): Set<String> {
    val failures = recentlyFailedPlaybackClients[videoId] ?: return emptySet()
    val now = System.currentTimeMillis()

    failures.entries.forEach { (clientKey, failedAt) ->
        if ((now - failedAt) > PLAYBACK_CLIENT_FAILURE_TTL_MS) {
            failures.remove(clientKey, failedAt)
        }
    }

    if (failures.isEmpty()) recentlyFailedPlaybackClients.remove(videoId, failures)
    return failures.keys.toSet()
}

private val PlayerResponse.isPlayable: Boolean
    get() = (playabilityStatus?.status == "OK") &&
        (streamingData?.highestQualityFormat != null)

suspend fun Innertube.player(videoId: String) =
    player(PlayerBody(videoId = videoId))

suspend fun Innertube.player(body: PlayerBody, clientOverride: Context? = null) = runCatchingNonCancellable {
    suspend fun request(context: Context): PlayerResponse {
        val requestContext = context.withVisitorData()
        val endpoint = if (requestContext.client.music) PLAYER else YOUTUBE_PLAYER
        val response = client.post(endpoint) {
            setBody(body.copy(context = requestContext))
            applyContext(requestContext)
            mask("playabilityStatus.status,playabilityStatus.reason,playerConfig.audioConfig,streamingData.adaptiveFormats,streamingData.formats,streamingData.expiresInSeconds,videoDetails.videoId")
        }.body<PlayerResponse>()

        return response.copy(
            streamHeaders = requestContext.client.streamHeaders,
            clientKey = requestContext.client.id,
        )
    }

    var response: PlayerResponse? = null
    var lastError: Throwable? = null

    // Android VR profiles were removed from automatic playback because their URLs fail on later
    // byte ranges. Keep the muxed iOS Producer stream as the final, lower-quality fallback.
    val playbackContexts = clientOverride?.let(::listOf) ?: listOf(
        Context.DefaultVisionOS,
        Context.DefaultAndroidVR,
        Context.DefaultAndroidVRLegacy,
        Context.DefaultIOSProducer,
    )
    val failedClients = failedPlaybackClients(body.videoId)
    val availableContexts = if (clientOverride != null) {
        playbackContexts
    } else {
        playbackContexts.filterNot { (client) -> client.id in failedClients }
    }

    check(availableContexts.isNotEmpty()) {
        "All available playback clients recently failed for video ${body.videoId}; failures expire after five minutes"
    }

    for (context in availableContexts) {
        val result = runCatching { request(context) }
        result.onSuccess { candidate ->
            if (response == null || candidate.isPlayable) {
                response = candidate
            }
            if (candidate.isPlayable) {
                return@runCatchingNonCancellable candidate
            }
        }.onFailure { lastError = it }
    }

    response ?: throw (lastError ?: IllegalStateException("YouTube did not return a player response"))
}
