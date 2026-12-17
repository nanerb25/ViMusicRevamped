package com.nanerbs25.vimusicrevamped.ui.items

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.media3.datasource.cache.ContentMetadata
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextPlaceholder
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.shimmer
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import it.vfsfitvnm.innertube.Innertube

private fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun rememberIsDownloaded(mediaId: String?): Boolean {
    val context = LocalContext.current
    val format by Database.format(mediaId.orEmpty()).collectAsState(initial = null)
    val binder = LocalPlayerServiceBinder.current
    return remember(mediaId, format, binder) {
        if (mediaId.isNullOrBlank()) {
            false
        } else {
            val fileExists = context.filesDir.resolve("downloads/$mediaId.cache").exists()
            val contentLength = format?.contentLength ?: runCatching {
                ContentMetadata.getContentLength(binder?.cache?.getContentMetadata(mediaId) ?: return@runCatching 0L)
            }.getOrDefault(0L)

            val isFullyCached = if (contentLength > 0L) {
                binder?.cache?.isCached(mediaId, 0, contentLength) == true ||
                binder?.cache?.isCached("$mediaId:video", 0, contentLength) == true
            } else {
                val cachedBytes = (binder?.cache?.getCachedBytes(mediaId, 0, Long.MAX_VALUE) ?: 0L) +
                                  (binder?.cache?.getCachedBytes("$mediaId:video", 0, Long.MAX_VALUE) ?: 0L)
                cachedBytes > 0L && cachedBytes >= (format?.contentLength ?: cachedBytes)
            }

            fileExists || isFullyCached
        }
    }
}

@Composable
fun SongItem(
    song: Innertube.SongItem,
    thumbnailSizePx: Int,
    thumbnailSizeDp: Dp,
    modifier: Modifier = Modifier,
    durationText: String? = song.durationText,
    onThumbnailContent: (@Composable BoxScope.() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    itemInfoSpacing: Dp = Dimensions.itemInfoSpacing
) {
    val isDownloaded = rememberIsDownloaded(song.key)
    val formattedAuthors = remember(song.authors) {
        song.authors?.joinToString("") { it.name.orEmpty() }
    }
    SongItem(
        thumbnailUrl = song.thumbnail?.size(thumbnailSizePx),
        title = song.info?.name,
        authors = formattedAuthors,
        duration = durationText,
        explicit = song.explicit,
        isDownloaded = isDownloaded,
        thumbnailSizeDp = thumbnailSizeDp,
        modifier = modifier,
        onThumbnailContent = onThumbnailContent,
        trailingContent = trailingContent,
        itemInfoSpacing = itemInfoSpacing
    )
}

@Composable
fun SongItem(
    song: MediaItem,
    thumbnailSizeDp: Dp,
    thumbnailSizePx: Int,
    modifier: Modifier = Modifier,
    onThumbnailContent: (@Composable BoxScope.() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    itemInfoSpacing: Dp = Dimensions.itemInfoSpacing
) {
    val isDownloaded = rememberIsDownloaded(song.mediaId)
    val resolvedDuration = remember(song.mediaMetadata) {
        song.mediaMetadata.extras?.getString("durationText")
            ?.takeIf { it.isNotBlank() && it != "0:00" }
            ?: song.mediaMetadata.durationMs?.takeIf { it > 0L }?.let(::formatDurationMs)
    }
    SongItem(
        thumbnailUrl = song.mediaMetadata.artworkUri.thumbnail(thumbnailSizePx)?.toString(),
        title = song.mediaMetadata.title?.toString(),
        authors = song.mediaMetadata.artist?.toString(),
        duration = resolvedDuration,
        explicit = song.mediaMetadata.extras?.getBoolean("explicit") == true,
        isDownloaded = isDownloaded,
        thumbnailSizeDp = thumbnailSizeDp,
        onThumbnailContent = onThumbnailContent,
        trailingContent = trailingContent,
        modifier = modifier,
        itemInfoSpacing = itemInfoSpacing
    )
}

@Composable
fun SongItem(
    song: Song,
    thumbnailSizePx: Int,
    thumbnailSizeDp: Dp,
    modifier: Modifier = Modifier,
    onThumbnailContent: (@Composable BoxScope.() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    itemInfoSpacing: Dp = Dimensions.itemInfoSpacing
) {
    val isDownloaded = rememberIsDownloaded(song.id) || song.downloadedAt != null
    SongItem(
        thumbnailUrl = song.thumbnailUrl?.thumbnail(thumbnailSizePx),
        title = song.title,
        authors = song.artistsText,
        duration = song.durationText,
        explicit = false,
        isDownloaded = isDownloaded,
        thumbnailSizeDp = thumbnailSizeDp,
        onThumbnailContent = onThumbnailContent,
        trailingContent = trailingContent,
        modifier = modifier,
        itemInfoSpacing = itemInfoSpacing
    )
}

@Composable
fun SongItem(
    thumbnailUrl: String?,
    title: String?,
    authors: String?,
    duration: String?,
    explicit: Boolean = false,
    isDownloaded: Boolean = false,
    thumbnailSizeDp: Dp,
    modifier: Modifier = Modifier,
    onThumbnailContent: (@Composable BoxScope.() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    itemInfoSpacing: Dp = Dimensions.itemInfoSpacing
) {
    SongItem(
        title = title,
        authors = authors,
        duration = duration,
        explicit = explicit,
        isDownloaded = isDownloaded,
        thumbnailSizeDp = thumbnailSizeDp,
        thumbnailContent = {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .clip(LocalAppearance.current.thumbnailShape)
                    .fillMaxSize()
            )

            onThumbnailContent?.invoke(this)
        },
        modifier = modifier,
        trailingContent = trailingContent,
        itemInfoSpacing = itemInfoSpacing
    )
}

@Composable
fun SongItem(
    thumbnailContent: @Composable BoxScope.() -> Unit,
    title: String?,
    authors: String?,
    duration: String?,
    explicit: Boolean = false,
    isDownloaded: Boolean = false,
    thumbnailSizeDp: Dp,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    itemInfoSpacing: Dp = Dimensions.itemInfoSpacing
) {
    val (colorPalette, typography) = LocalAppearance.current

    ItemContainer(
        alternative = false,
        thumbnailSizeDp = thumbnailSizeDp,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(thumbnailSizeDp)
        ) {
            thumbnailContent()
        }

        ItemInfoContainer(spacing = itemInfoSpacing) {
            trailingContent?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        text = title ?: "",
                        style = typography.xs.semiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                    )

                    it()
                }
            } ?: BasicText(
                text = title ?: "",
                style = typography.xs.semiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (explicit) {
                        Image(
                            painter = painterResource(R.drawable.explicit),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    BasicText(
                        text = authors ?: "",
                        style = typography.xs.semiBold.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                duration?.takeIf { it.isNotBlank() && it != "0:00" }?.let { durationStr ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        if (isDownloaded) {
                            Image(
                                painter = painterResource(R.drawable.download),
                                contentDescription = "Downloaded",
                                colorFilter = ColorFilter.tint(colorPalette.accent),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        BasicText(
                            text = durationStr,
                            style = typography.xxs.secondary.medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SongItemPlaceholder(
    thumbnailSizeDp: Dp,
    modifier: Modifier = Modifier
) {
    val (colorPalette) = LocalAppearance.current
    val thumbnailShape = LocalAppearance.current.thumbnailShape

    ItemContainer(
        alternative = false,
        thumbnailSizeDp = thumbnailSizeDp,
        modifier = modifier
    ) {
        Spacer(
            modifier = Modifier
                .background(color = colorPalette.shimmer, shape = thumbnailShape)
                .size(thumbnailSizeDp)
        )

        ItemInfoContainer {
            TextPlaceholder()
            TextPlaceholder()
        }
    }
}
