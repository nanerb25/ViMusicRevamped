package it.vfsfitvnm.innertube.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class PlayerResponse(
    val playabilityStatus: PlayabilityStatus? = null,
    val playerConfig: PlayerConfig? = null,
    val streamingData: StreamingData? = null,
    val videoDetails: VideoDetails? = null,
    @Transient val streamHeaders: Map<String, String> = emptyMap(),
    @Transient val clientKey: String? = null
) {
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
            // For music clients only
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
        /** Highest quality direct video stream that also contains audio. */
        val highestQualityVideoFormat: AdaptiveFormat?
            get() = formats.orEmpty()
                .filter { format ->
                    !format.url.isNullOrBlank() &&
                        format.mimeType.startsWith("video/") &&
                        listOf("mp4a", "opus", "vorbis", "mp3")
                            .any { codec -> format.mimeType.contains(codec, ignoreCase = true) }
                }
                .maxByOrNull { it.bitrate ?: 0L }
                ?: (adaptiveFormats.orEmpty() + formats.orEmpty())
                    .filter { format ->
                        !format.url.isNullOrBlank() &&
                            format.mimeType.startsWith("video/") &&
                            listOf("mp4a", "opus", "vorbis", "mp3")
                                .any { codec -> format.mimeType.contains(codec, ignoreCase = true) }
                    }
                    .maxByOrNull { it.bitrate ?: 0L }

        val highestQualityFormat: AdaptiveFormat?
            get() {
                val combined = adaptiveFormats.orEmpty() + formats.orEmpty()
                val audioFormats = combined.filter { !it.url.isNullOrBlank() && it.mimeType.startsWith("audio/") }
                if (audioFormats.isNotEmpty()) {
                    return audioFormats.findLast { it.itag == 251 }
                        ?: audioFormats.findLast { it.itag == 140 }
                        ?: audioFormats.findLast { it.itag == 250 }
                        ?: audioFormats.findLast { it.itag == 249 }
                        ?: audioFormats.findLast { it.itag == 139 }
                        ?: audioFormats.maxByOrNull { it.bitrate ?: 0L }
                }
                return combined
                    .filter { format ->
                        !format.url.isNullOrBlank() &&
                            format.mimeType.startsWith("video/") &&
                            listOf("mp4a", "opus", "vorbis", "mp3")
                                .any { codec -> format.mimeType.contains(codec, ignoreCase = true) }
                    }
                    .maxByOrNull { it.bitrate ?: 0L }
            }

        @Serializable
        data class AdaptiveFormat(
            val itag: Int,
            val mimeType: String,
            val bitrate: Long? = null,
            val averageBitrate: Long? = null,
            val contentLength: Long? = null,
            val audioQuality: String? = null,
            val approxDurationMs: Long? = null,
            val lastModified: Long? = null,
            val loudnessDb: Double? = null,
            val audioSampleRate: Int? = null,
            val url: String? = null,
        )
    }

    @Serializable
    data class VideoDetails(
        val videoId: String? = null
    )
}
