package com.nanerbs25.vimusicrevamped.service

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.models.Format
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.transaction
import com.nanerbs25.vimusicrevamped.utils.RangeHandlerDataSourceFactory
import com.nanerbs25.vimusicrevamped.utils.formatAsDuration
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.player
import it.vfsfitvnm.innertube.requests.song
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val executor = Executors.newCachedThreadPool()
private val coroutineScope = CoroutineScope(
    executor.asCoroutineDispatcher() +
            SupervisorJob() +
            CoroutineName("PrecacheService-Worker-Scope")
)

private val mutableDownloadState = MutableStateFlow(false)
val downloadState = mutableDownloadState.asStateFlow()

private val mutableCachingMediaId = MutableStateFlow<String?>(null)
val cachingMediaIdState = mutableCachingMediaId.asStateFlow()

@OptIn(UnstableApi::class)
class PrecacheService {
    companion object {
        fun scheduleCache(context: Context, mediaItem: MediaItem) {
            scheduleCache(
                context = context,
                mediaId = mediaItem.mediaId,
                title = mediaItem.mediaMetadata.title?.toString(),
                artist = mediaItem.mediaMetadata.artist?.toString(),
                durationText = mediaItem.mediaMetadata.extras?.getString("durationText")
            )
        }

        fun scheduleCache(
            context: Context,
            mediaId: String,
            title: String?,
            artist: String?,
            durationText: String? = null
        ) {
            val isLocal = mediaId.startsWith("content://")
            Log.d("PrecacheService", "scheduleCache called for mediaId: $mediaId, title: $title, isLocal: $isLocal")
            if (isLocal) {
                Toast.makeText(context, "Cannot cache local file", Toast.LENGTH_SHORT).show()
                return
            }

            Toast.makeText(context, "Caching started...", Toast.LENGTH_SHORT).show()
            coroutineScope.launch(Dispatchers.IO) {
                val cache = PlayerService.getCache(context)
                val streamCacheKey = mediaId

                runCatching {
                    mutableCachingMediaId.update { mediaId }
                    mutableDownloadState.update { true }

                    val response = Innertube.player(videoId = mediaId)?.getOrThrow()
                    if (response?.videoDetails?.videoId != mediaId) {
                        Log.e("PrecacheService", "VideoId mismatch for $mediaId")
                        return@runCatching
                    }

                    val format = response.streamingData?.highestQualityFormat
                    val url = format?.url
                    if (url == null) {
                        Log.e("PrecacheService", "No playable format found for $mediaId")
                        return@runCatching
                    }

                    val songItem = if (title == null || artist == null || durationText == null) {
                        Innertube.song(mediaId)?.getOrNull()
                    } else {
                        null
                    }

                    val resolvedTitle = title ?: response.videoDetails?.title ?: songItem?.info?.name ?: "Unknown"
                    val resolvedArtist = artist ?: response.videoDetails?.author ?: songItem?.authors?.joinToString(separator = ", ") { it.name.orEmpty() }
                    val resolvedDurationText = durationText
                        ?: response.videoDetails?.lengthSeconds?.toLongOrNull()?.let { formatAsDuration(it * 1000) }
                        ?: songItem?.durationText

                    transaction {
                        Database.insert(
                            Song(
                                id = mediaId,
                                title = resolvedTitle,
                                artistsText = resolvedArtist,
                                durationText = resolvedDurationText,
                                thumbnailUrl = "https://i.ytimg.com/vi/$mediaId/hqdefault.jpg"
                            )
                        )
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

                    val dataSpecBuilder = DataSpec.Builder()
                        .setUri(Uri.parse(url))
                        .setKey(streamCacheKey)
                        .setHttpRequestHeaders(response.streamHeaders)

                    // Only bound length when known; leaving it unset lets CacheWriter read until actual EOF
                    format.contentLength?.takeIf { it > 0L }?.let { len ->
                        dataSpecBuilder.setLength(len)
                    }

                    val cacheSinkFactory = CacheDataSink.Factory()
                        .setCache(cache)
                        .setFragmentSize(128L * 1024L)

                    val cacheDataSourceFactory = CacheDataSource.Factory()
                        .setCache(cache)
                        .setCacheWriteDataSinkFactory(cacheSinkFactory)
                        .setUpstreamDataSourceFactory(
                            RangeHandlerDataSourceFactory(
                                DefaultDataSource.Factory(
                                    context.applicationContext,
                                    DefaultHttpDataSource.Factory()
                                        .setConnectTimeoutMs(30000)
                                        .setReadTimeoutMs(30000)
                                        .setAllowCrossProtocolRedirects(true)
                                        .setUserAgent("Mozilla/5.0 (Windows NT 10.0; rv:91.0) Gecko/20100101 Firefox/91.0")
                                )
                            )
                        )

                    val cacheWriter = CacheWriter(
                        cacheDataSourceFactory.createDataSource(),
                        dataSpecBuilder.build(),
                        null,
                        null
                    )

                    cacheWriter.cache()
                    Log.d("PrecacheService", "Successfully cached $mediaId")
                }.onFailure { e ->
                    Log.e("PrecacheService", "Failed to cache $mediaId", e)
                    runCatching { cache.removeResource(streamCacheKey) }.getOrNull()
                }.also {
                    mutableCachingMediaId.update { null }
                    mutableDownloadState.update { false }
                }
            }
        }
    }
}
