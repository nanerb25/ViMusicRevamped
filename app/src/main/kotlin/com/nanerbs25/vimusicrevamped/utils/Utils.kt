package com.nanerbs25.vimusicrevamped.utils

import android.net.Uri
import android.os.Build
import android.text.format.DateUtils
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.ContinuationBody
import it.vfsfitvnm.innertube.requests.playlistPage
import it.vfsfitvnm.innertube.utils.plus
import com.nanerbs25.vimusicrevamped.models.Song

const val isVideoPlaybackExtraKey = "isVideoPlayback"
const val isLocalMp3ExtraKey = "isLocalMp3"
const val thumbnailAspectRatioExtraKey = "thumbnailAspectRatio"

val Innertube.SongItem.asMediaItem: MediaItem
    get() = MediaItem.Builder()
        .setMediaId(key)
        .setUri(key)
        .setCustomCacheKey(key)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(info?.name)
                .setArtist(authors?.joinToString("") { it.name ?: "" })
                .setAlbumTitle(album?.name)
                .setArtworkUri(thumbnail?.url?.toUri())
                .setExtras(
                    bundleOf(
                        "albumId" to album?.endpoint?.browseId,
                        "durationText" to durationText,
                        thumbnailAspectRatioExtraKey to (
                            thumbnail?.width?.toFloat()?.div(thumbnail?.height?.toFloat() ?: 0f)
                                ?.takeIf { it.isFinite() && it > 0f }
                                ?: (16f / 9f)
                            ),
                        "artistNames" to authors?.filter { it.endpoint != null }?.mapNotNull { it.name },
                        "artistIds" to authors?.mapNotNull { it.endpoint?.browseId },
                    )
                )
                .build()
        )
        .build()

fun Innertube.VideoItem.asMediaItem(videoPlayback: Boolean = false): MediaItem =
    MediaItem.Builder()
        .setMediaId(key)
        .setUri(key)
        .setCustomCacheKey(key)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(info?.name)
                .setArtist(authors?.joinToString("") { it.name ?: "" })
                .setArtworkUri(thumbnail?.url?.toUri())
                .setExtras(
                    bundleOf(
                        isVideoPlaybackExtraKey to videoPlayback,
                        thumbnailAspectRatioExtraKey to (
                            thumbnail?.width?.toFloat()?.div(thumbnail?.height?.toFloat() ?: 0f)
                                ?.takeIf { it.isFinite() && it > 0f }
                                ?: (16f / 9f)
                            ),
                        "durationText" to durationText,
                        "artistNames" to authors?.filter { it.endpoint != null }?.mapNotNull { it.name } ,
                        "artistIds" to authors?.mapNotNull { it.endpoint?.browseId },
                    )
                )
                .build()
        )
        .build()

val Song.asMediaItem: MediaItem
    get() = MediaItem.Builder()
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artistsText)
                .setArtworkUri(thumbnailUrl?.toUri())
                .setExtras(
                    bundleOf(
                        "durationText" to durationText
                    )
                )
                .build()
        )
        .setMediaId(id)
        .setUri(id)
        .setCustomCacheKey(id)
        .build()

private val googleThumbnailSizeSuffixRegex = Regex("-[whs]\\d+.*$")

fun String?.thumbnail(size: Int): String? {
    val url = this ?: return null
    return when {
        url.startsWith("https://lh3.googleusercontent.com") ||
            url.startsWith("https://yt3.googleusercontent.com") -> {
            val baseUrl = if (url.contains('=')) url.substringBefore('=').replace(googleThumbnailSizeSuffixRegex, "") else url
            "$baseUrl=w$size-h$size"
        }
        url.startsWith("https://yt3.ggpht.com") -> {
            val baseUrl = if (url.contains('=')) url.substringBefore('=').replace(googleThumbnailSizeSuffixRegex, "") else url
            "$baseUrl=w$size-h$size-s$size"
        }
        (url.startsWith("https://i.ytimg.com/vi/") || url.startsWith("https://i.ytimg.com/vi_webp/")) &&
            size > 320 && !url.contains('?') -> {
            when {
                url.endsWith("/default.jpg") -> url.removeSuffix("/default.jpg") + "/hqdefault.jpg"
                url.endsWith("/mqdefault.jpg") -> url.removeSuffix("/mqdefault.jpg") + "/hqdefault.jpg"
                url.endsWith("/default.webp") -> url.removeSuffix("/default.webp") + "/hqdefault.webp"
                url.endsWith("/mqdefault.webp") -> url.removeSuffix("/mqdefault.webp") + "/hqdefault.webp"
                else -> url
            }
        }
        else -> url
    }
}

fun Uri?.thumbnail(size: Int): Uri? {
    return this?.toString().thumbnail(size)?.toUri()
}

fun formatAsDuration(millis: Long) = DateUtils.formatElapsedTime(millis / 1000).removePrefix("0")

suspend fun Result<Innertube.PlaylistOrAlbumPage>.completed(): Result<Innertube.PlaylistOrAlbumPage>? {
    var playlistPage = getOrNull() ?: return null

    while (playlistPage.songsPage?.continuation != null) {
        val continuation = playlistPage.songsPage?.continuation!!
        val otherPlaylistPageResult = Innertube.playlistPage(ContinuationBody(continuation = continuation)) ?: break

        if (otherPlaylistPageResult.isFailure) break

        otherPlaylistPageResult.getOrNull()?.let { otherSongsPage ->
            playlistPage = playlistPage.copy(songsPage = playlistPage.songsPage + otherSongsPage)
        }
    }

    return Result.success(playlistPage)
}

inline val isAtLeastAndroid6
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M

inline val isAtLeastAndroid8
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

inline val isAtLeastAndroid12
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

inline val isAtLeastAndroid13
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
