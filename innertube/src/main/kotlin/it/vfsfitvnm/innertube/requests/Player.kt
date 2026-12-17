package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.VisitorData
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

@Suppress("UnusedReceiverParameter")
fun Innertube.clearPlaybackFailures(videoId: String? = null) {
    if (videoId == null) {
        recentlyFailedPlaybackClients.clear()
    } else {
        recentlyFailedPlaybackClients.remove(videoId)
    }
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

private val PlayerResponse.isVideoPlayable: Boolean
    get() = (playabilityStatus?.status == "OK") &&
        (
            (streamingData?.bestAdaptiveVideoFormat != null && streamingData.highestQualityFormat != null) ||
                streamingData?.highestQualityMuxedVideoFormat != null
            )

private val PlayerResponse.isVisitorDataRejected: Boolean
    get() = playabilityStatus?.status in setOf("LOGIN_REQUIRED", "UNPLAYABLE", "ERROR") &&
        playabilityStatus?.reason?.let { reason ->
            reason.contains("bot", ignoreCase = true) ||
                reason.contains("Sign in", ignoreCase = true) ||
                reason.contains("not available", ignoreCase = true)
        } == true

suspend fun Innertube.player(videoId: String) =
    player(PlayerBody(videoId = videoId))

suspend fun Innertube.player(
    body: PlayerBody,
    clientOverride: Context? = null,
    preferVideo: Boolean = false
) = runCatchingNonCancellable {
    suspend fun request(context: Context, forceRefreshVisitor: Boolean = false): PlayerResponse {
        val requestContext = if (forceRefreshVisitor) {
            val freshVisitor = if (context.client.music) {
                VisitorData.refresh()
            } else {
                VisitorData.refreshYouTubeVisitorData()
            }
            context.copy(client = context.client.copy(visitorData = freshVisitor))
        } else {
            context.withVisitorData()
        }
        val endpoint = if (requestContext.client.music) PLAYER else YOUTUBE_PLAYER
        val rawResponse = client.post(endpoint) {
            setBody(body.copy(context = requestContext))
            applyContext(requestContext)
        }.body<PlayerResponse>()

        if (!requestContext.client.music) {
            VisitorData.updateYouTubeVisitorData(rawResponse.responseContext?.visitorData)
        }

        // Backfill normalized audioConfig loudness from the selected format's loudnessDb when
        // non-music clients omit playerConfig.audioConfig, so Stats for Nerds and loudness
        // normalization never show "Unknown".
        val formatLoudness = rawResponse.streamingData?.highestQualityFormat?.loudnessDb
        val normalizedPlayerConfig = if (
            rawResponse.playerConfig?.audioConfig?.normalizedLoudnessDb == null &&
            formatLoudness != null
        ) {
            PlayerResponse.PlayerConfig(
                audioConfig = PlayerResponse.PlayerConfig.AudioConfig(
                    loudnessDb = formatLoudness - 7.0
                )
            )
        } else {
            rawResponse.playerConfig
        }

        return rawResponse.copy(
            playerConfig = normalizedPlayerConfig,
            streamHeaders = requestContext.client.streamHeaders,
            clientKey = requestContext.client.id,
        )
    }

    var response: PlayerResponse? = null
    var lastError: Throwable? = null
    var refreshedVisitor = false

    val playbackContexts = clientOverride?.let(::listOf) ?: listOf(
        Context.DefaultIOSProducer,
        Context.DefaultVisionOS,
        Context.DefaultWebEmbedded,
        Context.DefaultAndroid,
        Context.DefaultWeb,
        Context.DefaultAndroidVR,
        Context.DefaultAndroidVRLegacy,
    )
    val failedClients = failedPlaybackClients(body.videoId)
    val availableContexts = if (clientOverride != null) {
        playbackContexts
    } else {
        playbackContexts.filterNot { (client) -> client.id in failedClients }.ifEmpty {
            recentlyFailedPlaybackClients.remove(body.videoId)
            playbackContexts
        }
    }

    fun PlayerResponse.matchesPreference(): Boolean =
        if (preferVideo) isVideoPlayable else isPlayable

    for (context in availableContexts) {
        val result = runCatching { request(context) }
        result.onSuccess { candidate ->
            val current = response
            if (current == null || (!current.matchesPreference() && candidate.isPlayable)) {
                response = candidate
            }
            if (candidate.matchesPreference()) {
                return@runCatchingNonCancellable candidate
            }
            if (!refreshedVisitor && candidate.isVisitorDataRejected) {
                refreshedVisitor = true
                val retryCandidate = runCatching { request(context, forceRefreshVisitor = true) }.getOrNull()
                if (retryCandidate != null) {
                    if (retryCandidate.matchesPreference()) {
                        return@runCatchingNonCancellable retryCandidate
                    }
                    val updatedCurrent = response
                    if (updatedCurrent == null || (!updatedCurrent.matchesPreference() && retryCandidate.isPlayable)) {
                        response = retryCandidate
                    }
                }
            }
        }.onFailure { lastError = it }
    }

    response ?: throw (lastError ?: IllegalStateException("YouTube did not return a player response"))
}
