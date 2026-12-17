package com.nanerbs25.vimusicrevamped.utils

import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline

const val suggestedMediaItemExtraKey = "isSuggested"
const val playingFromTypeExtraKey = "playingFromType"
const val playingFromNameExtraKey = "playingFromName"
const val playlistTasteSourceBrowseIdExtraKey = "playlistTasteSourceBrowseId"
const val playlistTasteSourceNameExtraKey = "playlistTasteSourceName"
const val playlistTastePlayTimePreferencePrefix = "playlistTastePlayTime:"
const val playlistTasteNamePreferencePrefix = "playlistTasteName:"
const val playlistTasteSongPlayTimePreferencePrefix = "playlistTasteSongPlayTime:"

fun MediaItem.withPlayingFrom(type: String, name: String?): MediaItem {
    val existingExtras = mediaMetadata.extras ?: Bundle()
    val newExtras = Bundle(existingExtras).apply {
        putString(playingFromTypeExtraKey, type)
        if (name != null) putString(playingFromNameExtraKey, name)
    }
    return buildUpon()
        .setMediaMetadata(mediaMetadata.buildUpon().setExtras(newExtras).build())
        .build()
}

fun List<MediaItem>.withPlayingFrom(type: String, name: String?): List<MediaItem> =
    map { it.withPlayingFrom(type, name) }

val Player.currentWindow: Timeline.Window?
    get() = if (mediaItemCount == 0) null else currentTimeline.getWindow(currentMediaItemIndex, Timeline.Window())

val Timeline.mediaItems: List<MediaItem>
    get() = List(windowCount) {
        getWindow(it, Timeline.Window()).mediaItem
    }

inline val Timeline.windows: List<Timeline.Window>
    get() = List(windowCount) {
        getWindow(it, Timeline.Window())
    }

val Player.shouldBePlaying: Boolean
    get() = !(playbackState == Player.STATE_ENDED || !playWhenReady)

fun Player.seamlessPlay(mediaItem: MediaItem) {
    if (mediaItem.mediaId == currentMediaItem?.mediaId) {
        if (currentMediaItemIndex > 0) removeMediaItems(0, currentMediaItemIndex)
        if (currentMediaItemIndex < mediaItemCount - 1) removeMediaItems(currentMediaItemIndex + 1, mediaItemCount)
    } else {
        forcePlay(mediaItem)
    }
}

fun Player.shuffleQueue() {
    val mediaItems = currentTimeline.mediaItems.toMutableList().apply { removeAt(currentMediaItemIndex) }
    if (currentMediaItemIndex > 0) removeMediaItems(0, currentMediaItemIndex)
    if (currentMediaItemIndex < mediaItemCount - 1) removeMediaItems(currentMediaItemIndex + 1, mediaItemCount)
    addMediaItems(mediaItems.shuffled())
}

fun Player.forcePlay(mediaItem: MediaItem) {
    val rawType = mediaItem.mediaMetadata.extras?.getString(playingFromTypeExtraKey)?.trim()
    val isFromHomeSongs = rawType.equals("songs", ignoreCase = true)
    repeatMode = if (isFromHomeSongs) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF

    setMediaItem(mediaItem, true)
    playWhenReady = true
    prepare()
}

fun Player.forcePlayAtIndex(mediaItems: List<MediaItem>, mediaItemIndex: Int) {
    if (mediaItems.isEmpty()) return

    val targetItem = mediaItems.getOrNull(mediaItemIndex) ?: mediaItems.firstOrNull()
    val rawType = targetItem?.mediaMetadata?.extras?.getString(playingFromTypeExtraKey)?.trim()
    val isFromHomeSongs = rawType.equals("songs", ignoreCase = true)
    repeatMode = if (isFromHomeSongs) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF

    setMediaItems(mediaItems, mediaItemIndex, C.TIME_UNSET)
    playWhenReady = true
    prepare()
}

fun Player.forcePlayFromBeginning(mediaItems: List<MediaItem>) =
    forcePlayAtIndex(mediaItems, 0)

fun Player.forceSeekToPrevious() {
    if (hasPreviousMediaItem() || currentPosition > maxSeekToPreviousPosition) {
        seekToPrevious()
    } else if (mediaItemCount > 0) {
        seekTo(mediaItemCount - 1, C.TIME_UNSET)
    }
}

fun Player.forceSeekToNext() =
    if (hasNextMediaItem()) seekToNext() else seekTo(0, C.TIME_UNSET)

fun Player.addNext(mediaItem: MediaItem) {
    if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
        forcePlay(mediaItem)
    } else {
        addMediaItem(currentMediaItemIndex + 1, mediaItem)
    }
}

fun Player.enqueue(mediaItem: MediaItem) {
    if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
        forcePlay(mediaItem)
    } else {
        addMediaItem(mediaItemCount, mediaItem)
    }
}

fun Player.enqueue(mediaItems: List<MediaItem>) {
    if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
        forcePlayFromBeginning(mediaItems)
    } else {
        addMediaItems(mediaItemCount, mediaItems)
    }
}

fun Player.findNextMediaItemById(mediaId: String): MediaItem? {
    for (i in currentMediaItemIndex until mediaItemCount) {
        if (getMediaItemAt(i).mediaId == mediaId) {
            return getMediaItemAt(i)
        }
    }
    return null
}

fun MediaItem.asSuggested(): MediaItem {
    val extras = Bundle(mediaMetadata.extras ?: Bundle()).apply {
        putBoolean(suggestedMediaItemExtraKey, true)
    }

    return buildUpon()
        .setMediaMetadata(mediaMetadata.buildUpon().setExtras(extras).build())
        .build()
}

fun MediaItem.withPlaylistTasteSource(browseId: String, playlistName: String?): MediaItem {
    val extras = Bundle(mediaMetadata.extras ?: Bundle()).apply {
        putString(playlistTasteSourceBrowseIdExtraKey, browseId)
        putString(playlistTasteSourceNameExtraKey, playlistName)
    }

    return buildUpon()
        .setMediaMetadata(mediaMetadata.buildUpon().setExtras(extras).build())
        .build()
}
