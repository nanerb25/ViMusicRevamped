package com.nanerbs25.vimusicrevamped.ui.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.service.LoginRequiredException
import com.nanerbs25.vimusicrevamped.service.PlayableFormatNotFoundException
import com.nanerbs25.vimusicrevamped.service.UnplayableException
import com.nanerbs25.vimusicrevamped.service.VideoIdMismatchException
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.currentWindow
import com.nanerbs25.vimusicrevamped.utils.forceSeekToNext
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.visitorData
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException
import kotlin.time.Duration.Companion.milliseconds

@ExperimentalAnimationApi
@Composable
fun Thumbnail(
    isShowingLyrics: Boolean,
    onShowLyrics: (Boolean) -> Unit,
    isShowingStatsForNerds: Boolean,
    onShowStatsForNerds: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    skipTransitionForMediaId: String? = null,
    shape: Shape? = null
) {
    val binder = LocalPlayerServiceBinder.current
    val player = binder?.player ?: return

    val appearance = LocalAppearance.current
    val (colorPalette, typography) = appearance
    val resolvedShape = shape ?: appearance.playerThumbnailShape
    val thumbnailSizePx = (Dimensions.thumbnails.player.song - 64.dp).px
    val coroutineScope = rememberCoroutineScope()

    var nullableWindow by remember {
        mutableStateOf(player.currentWindow)
    }
    var error by remember {
        mutableStateOf<PlaybackException?>(player.playerError)
    }
    var isLoading by remember {
        mutableStateOf(
            (player.playbackState == Player.STATE_IDLE && player.playWhenReady) ||
                    player.playbackState == Player.STATE_BUFFERING
        )
    }
    var errorCounter by remember(error) { mutableIntStateOf(0) }

    var seekAnimationText by remember { mutableStateOf<String?>(null) }
    var seekAnimationSide by remember { mutableStateOf(Alignment.CenterStart) }

    LaunchedEffect(seekAnimationText) {
        if (seekAnimationText != null) {
            delay(600.milliseconds)
            seekAnimationText = null
        }
    }

    val retry: () -> Unit = {
        coroutineScope.launch {
            when (error?.cause?.cause) {
                is VideoIdMismatchException -> {
                    Innertube.visitorData = Innertube.visitorData().getOrNull()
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
    }

    player.DisposableListener {
        object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                nullableWindow = player.currentWindow
                isLoading = (player.playbackState == Player.STATE_IDLE && player.playWhenReady) ||
                        player.playbackState == Player.STATE_BUFFERING
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isLoading = (playbackState == Player.STATE_IDLE && player.playWhenReady) ||
                        playbackState == Player.STATE_BUFFERING
                error = player.playerError
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                isLoading = (player.playbackState == Player.STATE_IDLE && playWhenReady) ||
                        player.playbackState == Player.STATE_BUFFERING
            }

            override fun onPlayerError(playbackException: PlaybackException) {
                isLoading = false
                error = playbackException
                if (errorCounter == 0) {
                    errorCounter += 1
                    retry()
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
                val duration = 420
                val slideDirection = if (targetState.firstPeriodIndex > initialState.firstPeriodIndex) {
                    AnimatedContentTransitionScope.SlideDirection.Left
                } else {
                    AnimatedContentTransitionScope.SlideDirection.Right
                }

                ContentTransform(
                    targetContentEnter = slideIntoContainer(
                        towards = slideDirection,
                        animationSpec = tween(duration)
                    ) + fadeIn(animationSpec = tween(duration)),
                    initialContentExit = slideOutOfContainer(
                        towards = slideDirection,
                        animationSpec = tween(duration)
                    ) + fadeOut(animationSpec = tween(duration)),
                    sizeTransform = SizeTransform(clip = false)
                )
            }
        },
        contentKey = { it.mediaItem.mediaId },
        label = "thumbnailTransition",
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) { currentWindow ->
        val resolvedArtworkUri = remember(currentWindow.mediaItem.mediaId, thumbnailSizePx) {
            currentWindow.mediaItem.mediaMetadata.artworkUri.thumbnail(thumbnailSizePx)
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(resolvedShape)
                .background(Color.Black.copy(alpha = 0.2f))
        ) {
            if (resolvedArtworkUri != null) {
                AsyncImage(
                    model = resolvedArtworkUri,
                    contentDescription = currentWindow.mediaItem.mediaMetadata.title?.toString(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isShowingLyrics) {
                            detectTapGestures(
                                onTap = { },
                                onLongPress = { onShowStatsForNerds(true) },
                                onDoubleTap = { offset ->
                                    val width = size.width
                                    if (offset.x < width / 2f) {
                                        player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                                        seekAnimationText = "-10s"
                                        seekAnimationSide = Alignment.CenterStart
                                    } else {
                                        val maxPos = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                        player.seekTo((player.currentPosition + 10_000L).coerceAtMost(maxPos))
                                        seekAnimationText = "+10s"
                                        seekAnimationSide = Alignment.CenterEnd
                                    }
                                }
                            )
                        }
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.musical_notes),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorPalette.textDisabled),
                    modifier = Modifier.size(64.dp)
                )
            }

            // Double-tap seek animation badge matching CollapsedPlayer dark pill style
            Box(
                contentAlignment = seekAnimationSide,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
            ) {
                AnimatedVisibility(
                    visible = seekAnimationText != null,
                    enter = fadeIn(tween(150)),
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
                            style = typography.s.semiBold.color(Color.White)
                        )
                    }
                }
            }

            // Buffering indicator matching CollapsedPlayer MusicBars overlay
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
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    CircularWavyProgressIndicator()
                }
            }

            StatsForNerds(
                mediaId = currentWindow.mediaItem.mediaId,
                isDisplayed = isShowingStatsForNerds && error == null,
                onDismiss = { onShowStatsForNerds(false) }
            )

            PlaybackError(
                isDisplayed = error != null,
                messageProvider = {
                    when (error?.cause?.cause) {
                        is UnresolvedAddressException, is UnknownHostException ->
                            "A network error has occurred"
                        is PlayableFormatNotFoundException ->
                            "Couldn't find a playable audio format"
                        is UnplayableException ->
                            "The original video source of this song has been deleted"
                        is LoginRequiredException ->
                            "This song cannot be played due to server restrictions"
                        is VideoIdMismatchException ->
                            "Video ID mismatch or expired session. Retrying..."
                        else ->
                            "An unknown playback error has occurred"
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