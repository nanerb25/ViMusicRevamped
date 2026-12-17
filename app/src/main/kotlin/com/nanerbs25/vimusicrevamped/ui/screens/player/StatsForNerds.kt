package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.text.format.Formatter
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheSpan
import androidx.media3.datasource.cache.ContentMetadata
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.PlayerBody
import it.vfsfitvnm.innertube.requests.player
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.models.Format
import com.nanerbs25.vimusicrevamped.transaction
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.semiBold
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
@Composable
fun StatsForNerds(
    mediaId: String,
    isDisplayed: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isDisplayed) return

    val (colorPalette, typography) = LocalAppearance.current
    val context = LocalContext.current
    val binder = LocalPlayerServiceBinder.current ?: return

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colorPalette.background1,
        titleContentColor = colorPalette.text,
        textContentColor = colorPalette.text,
        title = {
            Text(
                text = "Stats for nerds",
                style = typography.m.semiBold
            )
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    text = "Okay",
                    style = typography.xs.semiBold
                )
            }
        },
        text = {
            val videoCacheKey = "$mediaId:video"

            var format by remember(mediaId) {
                mutableStateOf<Format?>(null)
            }

            var cachedBytes by remember(mediaId) {
                mutableLongStateOf(0L)
            }

            var totalBytes by remember(mediaId) {
                mutableLongStateOf(0L)
            }

            fun refreshCacheStats() {
                fun cachedForKey(key: String): Long {
                    val spanBytes = runCatching {
                        binder.cache.getCachedSpans(key).sumOf { it.length }
                    }.getOrDefault(0L)
                    val queriedBytes = runCatching {
                        binder.cache.getCachedBytes(key, 0L, Long.MAX_VALUE)
                    }.getOrDefault(0L)
                    val liveBytes = binder.getLiveCacheProgress(key)?.first ?: 0L
                    return maxOf(spanBytes, queriedBytes, liveBytes)
                }

                fun totalForKey(key: String): Long {
                    val liveTotal = binder.getLiveCacheProgress(key)?.second ?: 0L
                    val metadataLength = runCatching {
                        ContentMetadata.getContentLength(binder.cache.getContentMetadata(key))
                            .takeIf { it != C.LENGTH_UNSET.toLong() && it > 0L } ?: 0L
                    }.getOrDefault(0L)
                    return maxOf(liveTotal, metadataLength)
                }

                val resolvedCached = maxOf(
                    cachedForKey(mediaId),
                    cachedForKey(videoCacheKey)
                )
                val resolvedTotal = maxOf(
                    format?.contentLength?.takeIf { it > 0L } ?: 0L,
                    totalForKey(mediaId),
                    totalForKey(videoCacheKey)
                )

                cachedBytes = resolvedCached
                totalBytes = if (resolvedTotal > 0L) maxOf(resolvedTotal, resolvedCached) else 0L
            }

            LaunchedEffect(mediaId) {
                Database.format(mediaId).distinctUntilChanged().collectLatest { currentFormat ->
                    format = currentFormat
                    refreshCacheStats()

                    if (currentFormat?.itag == null) {
                        binder.player.currentMediaItem?.takeIf { it.mediaId == mediaId }?.let { mediaItem ->
                            withContext(Dispatchers.IO) {
                                delay(2000)
                                Innertube.player(PlayerBody(videoId = mediaId))?.onSuccess { response ->
                                    response.streamingData?.highestQualityFormat?.let { fmt ->
                                        val metadataLength = ContentMetadata
                                            .getContentLength(binder.cache.getContentMetadata(mediaId))
                                            .takeIf { it != C.LENGTH_UNSET.toLong() && it > 0L }

                                        transaction {
                                            Database.insert(mediaItem)
                                            Database.insert(
                                                Format(
                                                    songId = mediaId,
                                                    itag = fmt.itag,
                                                    mimeType = fmt.mimeType,
                                                    bitrate = fmt.bitrate,
                                                    loudnessDb = response.effectiveLoudnessDb
                                                        ?: response.playerConfig?.audioConfig?.normalizedLoudnessDb,
                                                    contentLength = fmt.contentLength?.takeIf { it > 0L }
                                                        ?: metadataLength,
                                                    lastModified = fmt.lastModified
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LaunchedEffect(mediaId, isDisplayed) {
                while (isActive) {
                    refreshCacheStats()
                    delay(200L)
                }
            }

            DisposableEffect(mediaId) {
                refreshCacheStats()

                val listener = object : Cache.Listener {
                    override fun onSpanAdded(cache: Cache, span: CacheSpan) = refreshCacheStats()
                    override fun onSpanRemoved(cache: Cache, span: CacheSpan) = refreshCacheStats()
                    override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) =
                        refreshCacheStats()
                }

                binder.cache.addListener(mediaId, listener)
                binder.cache.addListener(videoCacheKey, listener)

                onDispose {
                    binder.cache.removeListener(mediaId, listener)
                    binder.cache.removeListener(videoCacheKey, listener)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    BasicText(
                        text = "Id",
                        style = typography.xs.medium.color(colorPalette.textSecondary)
                    )
                    BasicText(
                        text = "Itag",
                        style = typography.xs.medium.color(colorPalette.textSecondary)
                    )
                    BasicText(
                        text = "Bitrate",
                        style = typography.xs.medium.color(colorPalette.textSecondary)
                    )
                    BasicText(
                        text = "Size",
                        style = typography.xs.medium.color(colorPalette.textSecondary)
                    )
                    BasicText(
                        text = "Cached",
                        style = typography.xs.medium.color(colorPalette.textSecondary)
                    )
                    BasicText(
                        text = "Loudness",
                        style = typography.xs.medium.color(colorPalette.textSecondary)
                    )
                }

                Column {
                    BasicText(
                        text = mediaId,
                        maxLines = 1,
                        style = typography.xs.semiBold.color(colorPalette.text)
                    )
                    BasicText(
                        text = format?.itag?.toString() ?: "Unknown",
                        maxLines = 1,
                        style = typography.xs.semiBold.color(colorPalette.text)
                    )
                    BasicText(
                        text = format?.bitrate?.let { "${it / 1000} kbps" } ?: "Unknown",
                        maxLines = 1,
                        style = typography.xs.semiBold.color(colorPalette.text)
                    )
                    BasicText(
                        text = if (totalBytes > 0L) {
                            Formatter.formatShortFileSize(context, totalBytes)
                        } else {
                            "Unknown"
                        },
                        maxLines = 1,
                        style = typography.xs.semiBold.color(colorPalette.text)
                    )
                    BasicText(
                        text = buildString {
                            append(Formatter.formatShortFileSize(context, cachedBytes))

                            if (totalBytes > 0L) {
                                val percentage = ((cachedBytes.toDouble() / totalBytes.toDouble()) * 100.0)
                                    .roundToInt()
                                    .coerceIn(0, 100)
                                append(" ($percentage%)")
                            }
                        },
                        maxLines = 1,
                        style = typography.xs.semiBold.color(colorPalette.accent)
                    )
                    BasicText(
                        text = format?.loudnessDb?.let { "%.2f dB".format(it) } ?: "Unknown",
                        maxLines = 1,
                        style = typography.xs.semiBold.color(colorPalette.text)
                    )
                }
            }
        },
        modifier = modifier
    )
}
