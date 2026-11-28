package com.nanerbs25.vimusicrevamped.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

@Composable
inline fun Player.DisposableListener(crossinline listenerProvider: () -> Player.Listener) {
    DisposableEffect(this) {
        val listener = listenerProvider()
        addListener(listener)
        listener.onMediaItemTransition(currentMediaItem, Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
        onDispose { removeListener(listener) }
    }
}

@Composable
fun Player.positionAndDurationState(): State<Pair<Long, Long>> {
    val state = remember {
        mutableStateOf(currentPosition to duration)
    }

    LaunchedEffect(this) {
        fun updateProgress() {
            val currentDuration = duration
            val boundedPosition = if (currentDuration != C.TIME_UNSET && currentDuration >= 0L) {
                currentPosition.coerceIn(0L, currentDuration)
            } else {
                currentPosition.coerceAtLeast(0L)
            }
            val stablePosition = if (playbackState == Player.STATE_ENDED &&
                currentDuration != C.TIME_UNSET && currentDuration >= 0L
            ) {
                currentDuration
            } else {
                boundedPosition
            }
            state.value = stablePosition to currentDuration
        }

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                updateProgress()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateProgress()
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                updateProgress()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updateProgress()
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                updateProgress()
            }
        }

        addListener(listener)
        updateProgress()

        val pollJob = launch {
            while (isActive) {
                delay(500)
                if (isPlaying) {
                    updateProgress()
                }
            }
        }

        try {
            suspendCancellableCoroutine<Nothing> { }
        } finally {
            pollJob.cancel()
            removeListener(listener)
        }
    }

    return state
}
