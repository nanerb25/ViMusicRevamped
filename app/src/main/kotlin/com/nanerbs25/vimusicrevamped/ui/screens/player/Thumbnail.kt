package com.nanerbs25.vimusicrevamped.ui.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.service.LoginRequiredException
import com.nanerbs25.vimusicrevamped.service.PlayableFormatNotFoundException
import com.nanerbs25.vimusicrevamped.service.UnplayableException
import com.nanerbs25.vimusicrevamped.service.VideoIdMismatchException
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.ui.components.MusicBars
import com.nanerbs25.vimusicrevamped.utils.currentWindow
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.forceSeekToNext
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.visitorData
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.semiBold
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

@ExperimentalAnimationApi
@Composable
fun Thumbnail(
    isShowingLyrics: Boolean,
    onShowLyrics: (Boolean) -> Unit,
    isShowingStatsForNerds: Boolean,
    onShowStatsForNerds: (Boolean) -> Unit,
    skipTransitionForMediaId: String? = null,
    shape: Shape? = null,
    modifier: Modifier = Modifier
) {
    val binder = LocalPlayerServiceBinder.current
    val player = binder?.player ?: return

    val thumbnailSizePx = (Dimensions.thumbnails.player.song - 64.dp).px

    var nullableWindow by remember {
        mutableStateOf(player.currentWindow)
    }

    var error by remember {
        mutableStateOf<PlaybackException?>(player.playerError)
    }
    var isLoading by remember {
        mutableStateOf(
            player.playbackState == Player.STATE_IDLE ||
                player.playbackState == Player.STATE_BUFFERING
        )
    }
    var errorCounter by remember(error) { mutableStateOf(0) }

    var seekAnimationText by remember { mutableStateOf<String?>(null) }
    var seekAnimationSide by remember { mutableStateOf(Alignment.CenterStart) }

    LaunchedEffect(seekAnimationText) {
        if (seekAnimationText != null) {
            delay(600)
            seekAnimationText = null
        }
    }

    val retry = {
        when (error?.cause?.cause) {
            is VideoIdMismatchException -> {
                runBlocking {
                    Innertube.visitorData = Innertube.visitorData().getOrNull()
                }
                player.prepare()
            }
            is UnplayableException -> {
                player.forceSeekToNext()
            }
            else -> {
                player.prepare()
            }
        }
    }

    player.DisposableListener {
        object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                nullableWindow = player.currentWindow
                isLoading = player.playbackState == Player.STATE_IDLE ||
                    player.playbackState == Player.STATE_BUFFERING
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isLoading = playbackState == Player.STATE_IDLE ||
                    playbackState == Player.STATE_BUFFERING
                error = player.playerError
            }

            override fun onPlayerError(playbackException: PlaybackException) {
                isLoading = false
                error = playbackException
                if (errorCounter == 0) {
                    retry()
                    errorCounter += 1
                }
            }
        }
    }

    val window = nullableWindow ?: return

    AnimatedContent(
        targetState = window,
        transitionSpec = {
            if (targetState.mediaItem.mediaId == skipTransitionForMediaId ||
                initialState.mediaItem.mediaId == targetState.mediaItem.mediaId
            ) {
                ContentTransform(
                    targetContentEnter = EnterTransition.None,
                    initialContentExit = ExitTransition.None,
                    sizeTransform = null
                )
            } else {
                val duration = 500
                val slideDirection = if (targetState.firstPeriodIndex > initialState.firstPeriodIndex)
                    AnimatedContentScope.SlideDirection.Left
                else AnimatedContentScope.SlideDirection.Right

                ContentTransform(
                    targetContentEnter = slideIntoContainer(
                        towards = slideDirection,
                        animationSpec = tween(duration)
                    ) + fadeIn(animationSpec = tween(duration)) + scaleIn(
                        initialScale = 0.85f,
                        animationSpec = tween(duration)
                    ),
                    initialContentExit = slideOutOfContainer(
                        towards = slideDirection,
                        animationSpec = tween(duration)
                    ) + fadeOut(animationSpec = tween(duration)) + scaleOut(
                        targetScale = 0.85f,
                        animationSpec = tween(duration)
                    ),
                    sizeTransform = SizeTransform(clip = false)
                )
            }
        },
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) { currentWindow ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape ?: LocalAppearance.current.thumbnailShape)
        ) {
            val artworkSize = minOf(maxWidth, maxHeight)

            AsyncImage(
                model = currentWindow.mediaItem.mediaMetadata.artworkUri.thumbnail(thumbnailSizePx),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = { onShowStatsForNerds(true) },
                            onDoubleTap = { offset ->
                                val width = size.width
                                if (offset.x < width / 2f) {
                                    player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                                    seekAnimationText = "-10s"
                                    seekAnimationSide = Alignment.CenterStart
                                } else {
                                    player.seekTo((player.currentPosition + 10_000L).coerceAtMost(player.duration))
                                    seekAnimationText = "+10s"
                                    seekAnimationSide = Alignment.CenterEnd
                                }
                            }
                        )
                    }
                    .fillMaxSize()
            )

            // Double tap seek animation badge overlay
            Box(
                contentAlignment = seekAnimationSide,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
            ) {
                AnimatedVisibility(
                    visible = seekAnimationText != null,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = tween(150)),
                    exit = fadeOut(animationSpec = tween(200))
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        BasicText(
                            text = seekAnimationText.orEmpty(),
                            style = LocalAppearance.current.typography.s.semiBold.color(Color.White)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isLoading && error == null,
                enter = fadeIn(animationSpec = tween(150)),
                exit = fadeOut(animationSpec = tween(200)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                ) {
                    MusicBars(
                        color = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Lyrics(
                mediaId = currentWindow.mediaItem.mediaId,
                isDisplayed = isShowingLyrics && error == null,
                onDismiss = { onShowLyrics(false) },
                ensureSongInserted = { query { Database.insert(currentWindow.mediaItem) } },
                size = artworkSize,
                mediaMetadataProvider = currentWindow.mediaItem::mediaMetadata,
                durationProvider = player::getDuration,
            )

            StatsForNerds(
                mediaId = currentWindow.mediaItem.mediaId,
                isDisplayed = isShowingStatsForNerds && error == null,
                onDismiss = { onShowStatsForNerds(false) }
            )

            PlaybackError(
                isDisplayed = error != null,
                messageProvider = {
                    when (error?.cause?.cause) {
                        is UnresolvedAddressException, is UnknownHostException -> "A network error has occurred"
                        is PlayableFormatNotFoundException -> "Couldn't find a playable audio format"
                        is UnplayableException -> "The original video source of this song has been deleted"
                        is LoginRequiredException -> "This song cannot be played due to server restrictions"
                        is VideoIdMismatchException -> "Video ID mismatch or expired session. Retrying..."
                        else -> "An unknown playback error has occurred"
                    }
                },
                onDismiss = {
                    error = null
                    retry()
                }
            )
        }
    }
}
