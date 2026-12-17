package it.vfsfitvnm.innertube.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class PlayerResponse(
    val responseContext: ResponseContext? = null,
    val playabilityStatus: PlayabilityStatus? = null,
    val playerConfig: PlayerConfig? = null,
    val streamingData: StreamingData? = null,
    val videoDetails: VideoDetails? = null,
    @Transient val streamHeaders: Map<String, String> = emptyMap(),
    @Transient val clientKey: String? = null
) {
    /**
     * Normalized loudness in dB for UI/Stats display and audio normalization.
     * Falls back to the selected audio format's `loudnessDb` when `playerConfig.audioConfig`
     * is omitted (common on non-music mobile clients like ANDROID_VR and VISIONOS).
     */
    val effectiveLoudnessDb: Float?
        get() = playerConfig?.audioConfig?.normalizedLoudnessDb
            ?: streamingData?.highestQualityFormat?.loudnessDb?.toFloat()

    @Serializable
    data class ResponseContext(
        val visitorData: String? = null
    )

    @Serializable
    data class PlayabilityStatus(
        val status: String? = null,
        val reason: String? = null
    )

    @Serializable
    data class PlayerConfig(
        val audioConfig: AudioConfig? = null
    ) {
        @Serializable
        data class AudioConfig(
            private val loudnessDb: Double? = null,
            private val perceptualLoudnessDb: Double? = null
        ) {
            val normalizedLoudnessDb: Float?
                get() = (loudnessDb ?: perceptualLoudnessDb)?.plus(7)?.toFloat()
        }
    }

    @Serializable
    data class StreamingData(
        val adaptiveFormats: List<AdaptiveFormat>? = null,
        val formats: List<AdaptiveFormat>? = null,
        val expiresInSeconds: Long? = null
    ) {
        private fun AdaptiveFormat.isDirectUrlPlayable(): Boolean =
            !url.isNullOrBlank() && signatureCipher.isNullOrBlank() && cipher.isNullOrBlank()

        private fun List<AdaptiveFormat>.pickBestAudioItag(): AdaptiveFormat? =
            findLast { it.itag == 251 }
                ?: findLast { it.itag == 140 }
                ?: findLast { it.itag == 250 }
                ?: findLast { it.itag == 249 }
                ?: findLast { it.itag == 139 }
                ?: maxByOrNull { it.bitrate ?: 0L }

        /** Highest quality direct muxed video stream that also contains audio. */
        val highestQualityMuxedVideoFormat: AdaptiveFormat?
            get() = (formats.orEmpty() + adaptiveFormats.orEmpty())
                .filter { format ->
                    format.isDirectUrlPlayable() &&
                        format.mimeType.startsWith("video/") &&
                        listOf("mp4a", "opus", "vorbis", "mp3")
                            .any { codec -> format.mimeType.contains(codec, ignoreCase = true) }
                }
                .maxByOrNull { it.bitrate ?: 0L }

        /** Best direct adaptive video-only stream (up to 1080p, preferring H.264/VP9 over AV1). */
        val bestAdaptiveVideoFormat: AdaptiveFormat?
            get() {
                val videoFormats = adaptiveFormats.orEmpty().filter { format ->
                    format.isDirectUrlPlayable() && format.mimeType.startsWith("video/")
                }
                if (videoFormats.isEmpty()) return null

                val compatibleCodecs = videoFormats.filter { format ->
                    !format.mimeType.contains("av01", ignoreCase = true)
                }.ifEmpty { videoFormats }

                val cappedResolution = compatibleCodecs.filter { format ->
                    (format.height ?: 0) in 1..1080
                }.ifEmpty { compatibleCodecs }

                return cappedResolution.maxWithOrNull(
                    compareBy<AdaptiveFormat>(
                        { it.height ?: 0 },
                        { if (it.mimeType.contains("avc1", ignoreCase = true) || it.mimeType.startsWith("video/mp4", ignoreCase = true)) 1 else 0 },
                        { it.fps ?: 0 },
                        { it.bitrate ?: 0L }
                    )
                )
            }

        /** Highest quality direct video stream (muxed if available, otherwise adaptive video). */
        val highestQualityVideoFormat: AdaptiveFormat?
            get() = highestQualityMuxedVideoFormat ?: bestAdaptiveVideoFormat

        val highestQualityFormat: AdaptiveFormat?
            get() {
                val combined = adaptiveFormats.orEmpty() + formats.orEmpty()
                val audioFormats = combined.filter {
                    it.isDirectUrlPlayable() && it.mimeType.startsWith("audio/")
                }
                if (audioFormats.isNotEmpty()) {
                    // Prefer formats that include `contentLength` so ExoPlayer CacheDataSource
                    // and Stats for Nerds report exact Size and Cached progress.
                    val sizedAudioFormats = audioFormats.filter { (it.contentLength ?: 0L) > 0L }
                    return (sizedAudioFormats.ifEmpty { audioFormats }).pickBestAudioItag()
                }
                val muxedFormats = combined.filter { format ->
                    format.isDirectUrlPlayable() &&
                        format.mimeType.startsWith("video/") &&
                        listOf("mp4a", "opus", "vorbis", "mp3")
                            .any { codec -> format.mimeType.contains(codec, ignoreCase = true) }
                }
                val sizedMuxed = muxedFormats.filter { (it.contentLength ?: 0L) > 0L }
                return (sizedMuxed.ifEmpty { muxedFormats }).maxByOrNull { it.bitrate ?: 0L }
            }

        @Serializable
        data class AdaptiveFormat(
            val itag: Int,
            val mimeType: String,
            val width: Int? = null,
            val height: Int? = null,
            val fps: Int? = null,
            val bitrate: Long? = null,
            val averageBitrate: Long? = null,
            val contentLength: Long? = null,
            val audioQuality: String? = null,
            val approxDurationMs: Long? = null,
            val lastModified: Long? = null,
            val loudnessDb: Double? = null,
            val audioSampleRate: Int? = null,
            val audioChannels: Int? = null,
            val url: String? = null,
            val signatureCipher: String? = null,
            val cipher: String? = null,
        ) {
            /**
             * Exact `contentLength` when supplied by YouTube, or an estimated byte size derived
             * from `(averageBitrate ?: bitrate)` and `approxDurationMs` when omitted.
             */
            val estimatedOrActualContentLength: Long?
                get() = contentLength?.takeIf { it > 0L } ?: run {
                    val effectiveBitrate = averageBitrate ?: bitrate ?: return@run null
                    val durationMs = approxDurationMs ?: return@run null
                    if (effectiveBitrate <= 0L || durationMs <= 0L) return@run null
                    (effectiveBitrate * durationMs) / 8000L
                }
        }
    }

    @Serializable
    data class VideoDetails(
        val videoId: String? = null,
        val title: String? = null,
        val author: String? = null,
        val lengthSeconds: String? = null
    )
}
