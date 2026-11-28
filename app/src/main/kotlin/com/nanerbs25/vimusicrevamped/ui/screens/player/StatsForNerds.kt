package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheSpan
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.PlayerBody
import it.vfsfitvnm.innertube.requests.player
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.models.Format
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.overlay
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.semiBold
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

@Composable
fun StatsForNerds(
    mediaId: String,
    isDisplayed: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val context = LocalContext.current
    val binder = LocalPlayerServiceBinder.current ?: return

    AnimatedVisibility(
        visible = isDisplayed,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val videoCacheKey = "$mediaId:video"

        fun getCachedBytes(): Long =
            maxOf(
                binder.cache.getCachedBytes(mediaId, 0, -1),
                binder.cache.getCachedBytes(videoCacheKey, 0, -1)
            )

        var cachedBytes by remember(mediaId) {
            mutableStateOf(getCachedBytes())
        }

        var format by remember {
            mutableStateOf<Format?>(null)
        }

        LaunchedEffect(mediaId) {
            Database.format(mediaId).distinctUntilChanged().collectLatest { currentFormat ->
                if (currentFormat?.itag == null) {
                    binder.player.currentMediaItem?.takeIf { it.mediaId == mediaId }?.let { mediaItem ->
                        withContext(Dispatchers.IO) {
                            delay(2000)
                            Innertube.player(PlayerBody(videoId = mediaId))?.onSuccess { response ->
                                response.streamingData?.highestQualityFormat?.let { format ->
                                    Database.insert(mediaItem)
                                    Database.insert(
                                        Format(
                                            songId = mediaId,
                                            itag = format.itag,
                                            mimeType = format.mimeType,
                                            bitrate = format.bitrate,
                                            loudnessDb = response.playerConfig?.audioConfig?.normalizedLoudnessDb,
                                            contentLength = format.contentLength,
                                            lastModified = format.lastModified
                                        )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    format = currentFormat
                }
            }
        }

        // Live polling for cache updates every 500ms
        LaunchedEffect(mediaId) {
            while (true) {
                cachedBytes = getCachedBytes()
                delay(500)
            }
        }

        DisposableEffect(mediaId) {
            val listener = object : Cache.Listener {
                override fun onSpanAdded(cache: Cache, span: CacheSpan) {
                    cachedBytes = getCachedBytes()
                }

                override fun onSpanRemoved(cache: Cache, span: CacheSpan) {
                    cachedBytes = getCachedBytes()
                }

                override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) =
                    Unit
            }

            binder.cache.addListener(mediaId, listener)
            binder.cache.addListener(videoCacheKey, listener)

            onDispose {
                binder.cache.removeListener(mediaId, listener)
                binder.cache.removeListener(videoCacheKey, listener)
            }
        }

        Box(
            modifier = modifier
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            onDismiss()
                        }
                    )
                }
                .background(colorPalette.overlay)
                .fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colorPalette.background1)
                    .padding(24.dp)
            ) {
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
                            text = format?.contentLength
                                ?.let { Formatter.formatShortFileSize(context, it) } ?: "Unknown",
                            maxLines = 1,
                            style = typography.xs.semiBold.color(colorPalette.text)
                        )
                        BasicText(
                            text = buildString {
                                append(Formatter.formatShortFileSize(context, cachedBytes))

                                format?.contentLength?.let { total ->
                                    if (total > 0) {
                                        val percentage = (cachedBytes.toFloat() / total * 100).roundToInt().coerceIn(0, 100)
                                        append(" ($percentage%)")
                                    }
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
            }
        }
    }
}
