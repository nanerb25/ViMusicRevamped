package it.vfsfitvnm.innertube.models

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ThumbnailRenderer(
    @JsonNames("croppedSquareThumbnailRenderer")
    val musicThumbnailRenderer: MusicThumbnailRenderer? = null
) {
    @Serializable
    data class MusicThumbnailRenderer(
        val thumbnail: Thumbnail? = null
    ) {
        @Serializable
        data class Thumbnail(
            val thumbnails: List<it.vfsfitvnm.innertube.models.Thumbnail>? = null
        )
    }
}
