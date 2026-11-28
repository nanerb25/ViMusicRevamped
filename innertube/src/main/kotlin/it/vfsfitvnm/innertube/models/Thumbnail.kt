package it.vfsfitvnm.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class Thumbnail(
    val url: String,
    val height: Int? = null,
    val width: Int? = null
) {
    val isResizable: Boolean
        get() = !url.startsWith("https://i.ytimg.com")

    fun size(size: Int): String {
        return when {
            url.startsWith("https://lh3.googleusercontent.com") ||
                url.startsWith("https://yt3.googleusercontent.com") -> {
                val baseUrl = url.substringBefore('=').replace(GOOGLE_SIZE_SUFFIX_REGEX, "")
                "$baseUrl=w$size-h$size"
            }
            url.startsWith("https://yt3.ggpht.com") -> {
                val baseUrl = url.substringBefore('=').replace(GOOGLE_SIZE_SUFFIX_REGEX, "")
                "$baseUrl=w$size-h$size-s$size"
            }
            else -> url
        }
    }

    private companion object {
        val GOOGLE_SIZE_SUFFIX_REGEX = Regex("-[whs]\\d+.*$")
    }
}

fun List<Thumbnail>.highestQuality(): Thumbnail? =
    filter { it.width != null && it.height != null }
        .maxByOrNull { it.width!! * it.height!! }
        ?: lastOrNull()
