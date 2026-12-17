package com.nanerbs25.vimusicrevamped.utils

import android.net.Uri
import android.os.Build
import android.text.format.DateUtils
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.ContinuationBody
import it.vfsfitvnm.innertube.requests.playlistPage
import it.vfsfitvnm.innertube.utils.plus
import com.nanerbs25.vimusicrevamped.models.Song
import kotlinx.coroutines.isActive

const val isVideoPlaybackExtraKey = "isVideoPlayback"
const val isLocalMp3ExtraKey = "isLocalMp3"
const val thumbnailAspectRatioExtraKey = "thumbnailAspectRatio"

private fun List<Innertube.Info<*>>?.formatArtistNamesOnly(): String? =
    this?.joinToString("") { it.name.orEmpty() }?.takeIf(String::isNotBlank)

@get:OptIn(UnstableApi::class)
val Innertube.SongItem.asMediaItem: MediaItem
    get() = MediaItem.Builder()
        .setMediaId(key)
        .setUri(key)
        .setCustomCacheKey(key)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(info?.name)
                .setArtist(authors.formatArtistNamesOnly())
                .setAlbumTitle(album?.name)
                .setArtworkUri(thumbnail?.url?.toUri())
                .setExtras(
                    bundleOf(
                        "albumId" to album?.endpoint?.browseId,
                        "durationText" to durationText,
                        "explicit" to explicit,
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

@OptIn(UnstableApi::class)
fun Innertube.VideoItem.asMediaItem(videoPlayback: Boolean = true): MediaItem =
    MediaItem.Builder()
        .setMediaId(key)
        .setUri(key)
        .setCustomCacheKey(if (videoPlayback) "$key:video" else key)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(info?.name)
                .setArtist(authors.formatArtistNamesOnly())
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
                        "explicit" to explicit,
                        "artistNames" to authors?.filter { it.endpoint != null }?.mapNotNull { it.name } ,
                        "artistIds" to authors?.mapNotNull { it.endpoint?.browseId },
                    )
                )
                .build()
        )
        .build()

@get:OptIn(UnstableApi::class)
val Song.asMediaItem: MediaItem
    get() = MediaItem.Builder()
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artistsText)
                .setArtworkUri(thumbnailUrl?.toUri())
                .setExtras(
                    bundleOf(
                        "durationText" to durationText,
                        "explicit" to explicit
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

@Suppress("LoopWithTooManyJumpStatements")
suspend fun Result<Innertube.PlaylistOrAlbumPage>.completed(
    maxDepth: Int = Int.MAX_VALUE,
    shouldDedup: Boolean = false
) = runCatching {
    val page = getOrThrow()
    val songs = page.songsPage?.items.orEmpty().toMutableList()

    if (songs.isEmpty()) return@runCatching page

    var continuation = page.songsPage?.continuation
    var depth = 0

    val context = kotlinx.coroutines.currentCoroutineContext()

    while (continuation != null && depth++ < maxDepth && (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive != false)) {
        val newSongs = Innertube
            .playlistPage(
                continuationBody = ContinuationBody(continuation = continuation)
            )
            ?.getOrNull()
            ?.takeUnless { it.items.isNullOrEmpty() } ?: break

        if (shouldDedup && newSongs.items?.any { it in songs } != false) break

        newSongs.items?.let { songs += it }
        continuation = newSongs.continuation
    }

    page.copy(
        songsPage = Innertube.ItemsPage(
            items = songs,
            continuation = null
        )
    )
}.also { it.exceptionOrNull()?.printStackTrace() }

inline val isAtLeastAndroid6
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M

inline val isAtLeastAndroid8
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

inline val isAtLeastAndroid12
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

inline val isAtLeastAndroid13
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
