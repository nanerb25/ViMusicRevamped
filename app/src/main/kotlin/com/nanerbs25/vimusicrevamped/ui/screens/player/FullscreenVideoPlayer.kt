package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.TextureView
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.components.SeekBar
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.formatAsDuration
import com.nanerbs25.vimusicrevamped.utils.positionAndDurationState
import com.nanerbs25.vimusicrevamped.utils.semiBold
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun FullscreenVideoPlayer(
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val (colorPalette, typography) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    val player = binder?.player ?: return

    var isControlsVisible by remember { mutableStateOf(true) }
    var videoAspectRatio by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                    if (ratio.isFinite() && ratio > 0f) {
                        videoAspectRatio = ratio.coerceIn(0.4f, 2.5f)
                    }
                }
            }
        }
        player.addListener(listener)
        if (player.videoSize.width > 0 && player.videoSize.height > 0) {
            val size = player.videoSize
            val ratio = (size.width.toFloat() * size.pixelWidthHeightRatio) / size.height.toFloat()
            if (ratio.isFinite() && ratio > 0f) {
                videoAspectRatio = ratio.coerceIn(0.4f, 2.5f)
            }
        }
        onDispose {
            player.removeListener(listener)
        }
    }

    DisposableEffect(Unit) {
        val activity = context as? Activity
        val window = activity?.window
        val oldOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        window?.let { w ->
            WindowInsetsControllerCompat(w, w.decorView).let { controller ->
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }

        onDispose {
            activity?.requestedOrientation = oldOrientation
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.let { w ->
                WindowInsetsControllerCompat(w, w.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(isControlsVisible) {
        if (isControlsVisible) {
            delay(2000.milliseconds)
            isControlsVisible = false
        }
    }

    val mediaItem = player.currentMediaItem
    val title = mediaItem?.mediaMetadata?.title?.toString()
    val artist = mediaItem?.mediaMetadata?.artist?.toString()

    val positionAndDuration by player.positionAndDurationState()
    val (position, duration) = positionAndDuration

    var scrubbingPosition by remember { mutableStateOf<Long?>(null) }
    val displayedPosition = scrubbingPosition ?: position

    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    DisposableEffect(player, textureViewRef) {
        val view = textureViewRef
        if (view != null) {
            player.setVideoTextureView(view)
        }
        onDispose {
            if (view != null) {
                player.clearVideoTextureView(view)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        isControlsVisible = !isControlsVisible
                    }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).also { view ->
                    textureViewRef = view
                    player.setVideoTextureView(view)
                }
            },
            update = { view ->
                player.setVideoTextureView(view)
            },
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (videoAspectRatio != null) {
                        Modifier.aspectRatio(videoAspectRatio!!)
                    } else {
                        Modifier
                    }
                )
        )

        AnimatedVisibility(
            visible = isControlsVisible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = title.orEmpty(),
                            style = typography.s.semiBold.copy(color = Color.White),
                            maxLines = 1
                        )
                        if (!artist.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            BasicText(
                                text = artist,
                                style = typography.xxs.copy(color = Color.White.copy(alpha = 0.7f)),
                                maxLines = 1
                            )
                        }
                    }

                    androidx.compose.material3.IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                    ) {
                        Image(
                            painter = painterResource(R.drawable.close),
                            contentDescription = "Exit fullscreen",
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    SeekBar(
                        value = displayedPosition,
                        minimumValue = 0,
                        maximumValue = duration,
                        onDragStart = {
                            scrubbingPosition = it
                        },
                        onDrag = { delta ->
                            scrubbingPosition = if (duration != C.TIME_UNSET) {
                                scrubbingPosition?.plus(delta)?.coerceIn(0, duration)
                            } else {
                                null
                            }
                        },
                        onDragEnd = {
                            scrubbingPosition?.let(player::seekTo)
                            scrubbingPosition = null
                        },
                        color = colorPalette.accent,
                        backgroundColor = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            androidx.compose.material3.IconButton(
                                onClick = {
                                    if (player.isPlaying) {
                                        player.pause()
                                    } else {
                                        player.play()
                                    }
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colorPalette.accent)
                            ) {
                                Image(
                                    painter = painterResource(if (player.isPlaying) R.drawable.pause else R.drawable.play),
                                    contentDescription = if (player.isPlaying) "Pause" else "Play",
                                    colorFilter = ColorFilter.tint(Color.White),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        BasicText(
                            text = "${formatAsDuration(displayedPosition)} / ${formatAsDuration(duration)}",
                            style = typography.xxs.copy(color = Color.White.copy(alpha = 0.8f))
                        )
                    }
                }
            }
        }
    }
}
