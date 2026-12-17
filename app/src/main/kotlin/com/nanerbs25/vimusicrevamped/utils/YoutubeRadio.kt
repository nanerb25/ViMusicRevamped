package com.nanerbs25.vimusicrevamped.utils

import android.util.Log
import androidx.media3.common.MediaItem
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.VisitorData
import it.vfsfitvnm.innertube.requests.nextPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "YouTubeRadio"

data class YouTubeRadio(
    private val videoId: String? = null,
    private var playlistId: String? = null,
    private var playlistSetVideoId: String? = null,
    private var parameters: String? = null
) {
    private var nextContinuation: String? = null

    init {
        if (playlistId.isNullOrBlank() && !videoId.isNullOrBlank()) {
            playlistId = "RDAMVM$videoId"
        }
    }

    suspend fun process(): List<MediaItem> {
        Log.d(TAG, "process() called: videoId=$videoId, playlistId=$playlistId, params=$parameters, continuation=$nextContinuation")
        var mediaItems: List<MediaItem>? = null

        nextContinuation = withContext(Dispatchers.IO) {
            val continuation = nextContinuation

            if (continuation == null) {
                var initialResult = Innertube.nextPage(
                    videoId = videoId,
                    playlistId = playlistId ?: videoId?.let { "RDAMVM$it" },
                    params = parameters,
                    playlistSetVideoId = playlistSetVideoId
                )

                if (initialResult == null || initialResult.isFailure) {
                    Log.w(TAG, "Innertube.nextPage failed. Refreshing VisitorData...")
                    VisitorData.refresh()
                    VisitorData.refreshYouTubeVisitorData()

                    initialResult = Innertube.nextPage(
                        videoId = videoId,
                        playlistId = videoId?.let { "RDAMVM$it" }
                    )
                }

                initialResult?.getOrNull()?.let { nextPage ->
                    playlistId = nextPage.playlistId ?: playlistId
                    parameters = nextPage.params ?: parameters
                    playlistSetVideoId = nextPage.playlistSetVideoId ?: playlistSetVideoId

                    mediaItems = nextPage.itemsPage?.items
                        ?.map(Innertube.SongItem::asMediaItem)
                        ?.map { it.asSuggested() }

                    nextPage.itemsPage?.continuation?.takeUnless { continuation == it }
                }
            } else {
                var continuationResult = Innertube.nextPage(continuation = continuation)
                if (continuationResult == null || continuationResult.isFailure) {
                    VisitorData.refresh()
                    VisitorData.refreshYouTubeVisitorData()
                    continuationResult = Innertube.nextPage(continuation = continuation)
                }

                continuationResult?.getOrNull()?.let { itemsPage ->
                    mediaItems = itemsPage?.items
                        ?.map(Innertube.SongItem::asMediaItem)
                        ?.map { it.asSuggested() }

                    itemsPage?.continuation?.takeUnless { continuation == it }
                }
            }
        }

        val items = mediaItems ?: emptyList()
        Log.d(TAG, "process() returning ${items.size} items, nextContinuation=$nextContinuation")
        return items
    }
}
