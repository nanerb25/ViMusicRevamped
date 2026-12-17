package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.content.Intent

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.enums.PlayerControlsAppearance
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.SeekBar
import com.nanerbs25.vimusicrevamped.ui.components.themed.IconButton
import com.nanerbs25.vimusicrevamped.utils.isWavySeekBarEnabledKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.ui.components.themed.ConfirmationDialog
import com.nanerbs25.vimusicrevamped.ui.components.themed.DefaultDialog
import com.nanerbs25.vimusicrevamped.ui.components.themed.DialogTextButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.ScrollingText
import com.nanerbs25.vimusicrevamped.ui.components.themed.SleepTimerDialog
import com.nanerbs25.vimusicrevamped.ui.screens.artistRoute
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.favoritesIcon
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.forceSeekToNext
import com.nanerbs25.vimusicrevamped.utils.forceSeekToPrevious
import com.nanerbs25.vimusicrevamped.utils.formatAsDuration
import com.nanerbs25.vimusicrevamped.utils.isLandscape
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.trackLoopEnabledKey
import com.nanerbs25.vimusicrevamped.utils.playerControlsAppearanceKey
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun Controls(
    mediaId: String,
    title: String?,
    artist: String?,
    artistId: String? = null,
    shouldBePlaying: Boolean,
    position: Long,
    duration: Long,
    modifier: Modifier = Modifier,
    showRecommendedLabel: Boolean = false,
    fullScreenThumbnail: Boolean = false,
    isShowingLyrics: Boolean = false
) {
    val (colorPalette, typography) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    binder?.player ?: return

    var trackLoopEnabled by rememberPreference(trackLoopEnabledKey, defaultValue = false)
    var controlsAppearance by rememberPreference(
        playerControlsAppearanceKey,
        PlayerControlsAppearance.Expressive
    )
    val centeredControls = controlsAppearance == PlayerControlsAppearance.Expressive

    var shuffleModeEnabled by remember(binder.player) {
        mutableStateOf(binder.player.shuffleModeEnabled)
    }

    binder.player.DisposableListener {
        object : Player.Listener {
            override fun onShuffleModeEnabledChanged(enabled: Boolean) {
                shuffleModeEnabled = enabled
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                trackLoopEnabled = repeatMode == Player.REPEAT_MODE_ONE
            }
        }
    }

    var scrubbingPosition by remember(mediaId) {
        mutableStateOf<Long?>(null)
    }
    val displayedPosition = scrubbingPosition ?: position

    var likedAt by rememberSaveable {
        mutableStateOf<Long?>(null)
    }

    LaunchedEffect(mediaId) {
        Database.likedAt(mediaId).distinctUntilChanged().collect { likedAt = it }
    }

    val coroutineScope = rememberCoroutineScope()
    val toggleLike = {
        val currentMediaItem = binder.player.currentMediaItem
        query {
            if (Database.like(
                    mediaId,
                    if (likedAt == null) System.currentTimeMillis() else null
                ) == 0
            ) {
                currentMediaItem
                    ?.takeIf { it.mediaId == mediaId }
                    ?.let { Database.insert(currentMediaItem, Song::toggleLike) }
            }
        }
    }

    val playInteractionSource = remember { MutableInteractionSource() }
    val isPlayPressed by playInteractionSource.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (isPlayPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )
    val playCornerRadius by animateDpAsState(
        targetValue = if (shouldBePlaying) 22.dp else 36.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )
    val playShape = RoundedCornerShape(playCornerRadius)

    val prevInteractionSource = remember { MutableInteractionSource() }
    val isPrevPressed by prevInteractionSource.collectIsPressedAsState()
    val prevScale by animateFloatAsState(
        targetValue = if (isPrevPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )
    val prevIconOffset = remember { Animatable(0f) }

    val nextInteractionSource = remember { MutableInteractionSource() }
    val isNextPressed by nextInteractionSource.collectIsPressedAsState()
    val nextScale by animateFloatAsState(
        targetValue = if (isNextPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )
    val nextIconOffset = remember { Animatable(0f) }

    val shuffleInteractionSource = remember { MutableInteractionSource() }
    val isShufflePressed by shuffleInteractionSource.collectIsPressedAsState()
    val shuffleScale by animateFloatAsState(
        targetValue = if (isShufflePressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )

    val repeatInteractionSource = remember { MutableInteractionSource() }
    val isRepeatPressed by repeatInteractionSource.collectIsPressedAsState()
    val repeatScale by animateFloatAsState(
        targetValue = if (isRepeatPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )


    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 1.dp) // FOUND IT: controls horizontal padding here officially
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 24.dp)
        ) {
            AnimatedVisibility(
                visible = isShowingLyrics,
                enter = fadeIn(tween(250)) + expandHorizontally(tween(250)),
                exit = fadeOut(tween(200)) + shrinkHorizontally(tween(200))
            ) {
                val songThumbnailPx = Dimensions.thumbnails.song.px
                val artworkModel = remember(mediaId, songThumbnailPx) {
                    binder.player.currentMediaItem?.mediaMetadata?.artworkUri?.thumbnail(songThumbnailPx)
                }
                Box(
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .size(52.dp)
                        .clip(LocalAppearance.current.thumbnailShape)
                ) {
                    AsyncImage(
                        model = artworkModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.weight(1f)
            ) {
                if (showRecommendedLabel) {
                    BasicText(
                        text = "Recommended For You",
                        style = typography.xxs.semiBold.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                ScrollingText(
                    text = title ?: "",
                    style = typography.l.bold,
                    maxLines = 1
                )
                ScrollingText(
                    text = artist ?: "",
                    style = typography.s.semiBold.secondary,
                    maxLines = 1,
                    modifier = if (artistId != null) {
                        Modifier.animatedClickable { artistRoute.global(artistId) }
                    } else {
                        Modifier
                    }
                )
            }

            FavoriteButton(
                isLiked = likedAt != null,
                onClick = toggleLike,
                tint = colorPalette.favoritesIcon
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        val isWavySeekBarEnabled by rememberPreference(isWavySeekBarEnabledKey, false)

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
                scrubbingPosition?.let(binder.player::seekTo)
                scrubbingPosition = null
            },
            color = colorPalette.text,
            backgroundColor = colorPalette.background2,
            shape = RoundedCornerShape(8.dp),
            isActive = binder.player.isPlaying,
            isWavy = isWavySeekBarEnabled,
            modifier = Modifier
                .padding(horizontal = 1.dp)
        )

        Spacer(
            modifier = Modifier
                .height(4.dp)
        )

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(start = 6.dp, end = 6.dp)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
            ) {
                BasicText(
                    text = formatAsDuration(displayedPosition),
                    style = typography.xxs.semiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
            ) {
                if (duration != C.TIME_UNSET) {
                    BasicText(
                        text = formatAsDuration(duration),
                        style = typography.xxs.semiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }
        }

        Spacer(
            modifier = Modifier
                .height(14.dp)
        )

        if (centeredControls) {
            CenteredTransportControls(
                isPlaying = shouldBePlaying,
                playScale = playScale,
                playInteractionSource = playInteractionSource,
                shuffleEnabled = shuffleModeEnabled,
                repeatEnabled = trackLoopEnabled,
                onPrevious = binder.player::forceSeekToPrevious,
                onPlayPause = {
                    if (shouldBePlaying) binder.player.pause() else {
                        if (binder.player.playbackState == Player.STATE_IDLE) binder.player.prepare()
                        binder.player.play()
                    }
                },
                onNext = binder.player::forceSeekToNext,
                onShuffle = { binder.player.shuffleModeEnabled = !binder.player.shuffleModeEnabled },
                onRepeat = { trackLoopEnabled = !trackLoopEnabled }
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(60.dp)
                            .graphicsLayer {
                                scaleX = playScale
                                scaleY = playScale
                            }
                            .clip(playShape)
                            .background(colorPalette.accent)
                            .animatedClickable(
                                interactionSource = playInteractionSource,
                                indication = LocalIndication.current
                            ) {
                                if (shouldBePlaying) {
                                    binder.player.pause()
                                } else {
                                    if (binder.player.playbackState == Player.STATE_IDLE) {
                                        binder.player.prepare()
                                    }
                                    binder.player.play()
                                }
                            }
                    ) {
                        AnimatedContent(
                            targetState = shouldBePlaying,
                            transitionSpec = {
                                ContentTransform(
                                    targetContentEnter = fadeIn(tween(150)),
                                    initialContentExit = fadeOut(tween(120))
                                )
                            }
                        ) { playing ->
                            Image(
                                painter = painterResource(if (playing) R.drawable.pause else R.drawable.play),
                                contentDescription = if (playing) "Pause" else "Play",
                                colorFilter = ColorFilter.tint(colorPalette.onAccent),
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = prevScale
                                scaleY = prevScale
                            }
                            .clip(CircleShape)
                            .background(colorPalette.accent.copy(alpha = if (colorPalette.isDark) 0.34f else 0.16f))
                            .animatedClickable(
                                interactionSource = prevInteractionSource,
                                indication = LocalIndication.current
                            ) {
                                coroutineScope.launch {
                                    prevIconOffset.snapTo(-10f)
                                    prevIconOffset.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                                binder.player.forceSeekToPrevious()
                            }
                    ) {
                        Image(
                            painter = painterResource(R.drawable.play_skip_back),
                            contentDescription = "Previous",
                            colorFilter = ColorFilter.tint(colorPalette.text),
                            modifier = Modifier
                                .size(25.dp)
                                .graphicsLayer { translationX = prevIconOffset.value }
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = nextScale
                                scaleY = nextScale
                            }
                            .clip(CircleShape)
                            .background(colorPalette.accent.copy(alpha = if (colorPalette.isDark) 0.34f else 0.16f))
                            .animatedClickable(
                                interactionSource = nextInteractionSource,
                                indication = LocalIndication.current
                            ) {
                                coroutineScope.launch {
                                    nextIconOffset.snapTo(10f)
                                    nextIconOffset.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                                binder.player.forceSeekToNext()
                            }
                    ) {
                        Image(
                            painter = painterResource(R.drawable.play_skip_forward),
                            contentDescription = "Next",
                            colorFilter = ColorFilter.tint(colorPalette.text),
                            modifier = Modifier
                                .size(25.dp)
                                .graphicsLayer { translationX = nextIconOffset.value }
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer {
                                scaleX = shuffleScale
                                scaleY = shuffleScale
                            }
                            .clip(CircleShape)
                            .background(colorPalette.background2)
                            .animatedClickable(
                                interactionSource = shuffleInteractionSource,
                                indication = LocalIndication.current
                            ) {
                                binder.player.shuffleModeEnabled = !binder.player.shuffleModeEnabled
                            }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.shuffle),
                            contentDescription = "Shuffle",
                            colorFilter = ColorFilter.tint(
                                if (shuffleModeEnabled) colorPalette.text else colorPalette.textDisabled
                            ),
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer {
                                scaleX = repeatScale
                                scaleY = repeatScale
                            }
                            .clip(CircleShape)
                            .background(colorPalette.background2)
                            .animatedClickable(
                                interactionSource = repeatInteractionSource,
                                indication = LocalIndication.current
                            ) {
                                val next = !trackLoopEnabled
                                trackLoopEnabled = next
                                binder.player.repeatMode = if (next) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                            }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.infinite),
                            contentDescription = "Repeat",
                            colorFilter = ColorFilter.tint(
                                if (trackLoopEnabled) colorPalette.text else colorPalette.textDisabled
                            ),
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
            }
        }

        val landscape = isLandscape
        Spacer(
            modifier = Modifier
                .height(if (landscape) 0.dp else 84.dp)
        )
    }
}

@Composable
private fun FavoriteButton(
    isLiked: Boolean,
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(46.dp)
            .clip(CircleShape)
            .animatedClickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(id = if (isLiked) R.drawable.heart else R.drawable.heart_outline),
            contentDescription = if (isLiked) "Unlike" else "Like",
            colorFilter = ColorFilter.tint(tint),
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
@OptIn(ExperimentalAnimationApi::class)
private fun CenteredTransportControls(
    isPlaying: Boolean,
    playScale: Float,
    playInteractionSource: MutableInteractionSource,
    shuffleEnabled: Boolean,
    repeatEnabled: Boolean,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit
) {
    val (colorPalette) = LocalAppearance.current

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val playButtonWidth = (maxWidth - 152.dp)
            .coerceAtLeast(72.dp)
            .coerceAtMost(136.dp)
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
        TransportActionButton(
            icon = R.drawable.shuffle,
            description = "Shuffle",
            tint = if (shuffleEnabled) colorPalette.text else colorPalette.textDisabled,
            size = 32,
            hasContainer = false,
            onClick = onShuffle
        )
        TransportActionButton(
            icon = R.drawable.play_skip_back,
            description = "Previous",
            tint = colorPalette.text,
            size = 54,
            height = 54,
            iconSize = 26.dp,
            shape = RoundedCornerShape(27.dp),
            containerColor = colorPalette.background2,
            animationDirection = -1f,
            onClick = onPrevious
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = playButtonWidth, height = 65.dp)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                }
                .clip(RoundedCornerShape(27.dp))
                .background(colorPalette.accent)
                .animatedClickable(
                    interactionSource = playInteractionSource,
                    indication = LocalIndication.current,
                    onClick = onPlayPause
                )
        ) {
            AnimatedContent(targetState = isPlaying) { playing ->
                Image(
                    painter = painterResource(if (playing) R.drawable.pause else R.drawable.play),
                    contentDescription = if (playing) "Pause" else "Play",
                    colorFilter = ColorFilter.tint(colorPalette.onAccent),
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        TransportActionButton(
            icon = R.drawable.play_skip_forward,
            description = "Next",
            tint = colorPalette.text,
            size = 54,
            height = 54,
            iconSize = 26.dp,
            shape = RoundedCornerShape(27.dp),
            containerColor = colorPalette.background2,
            animationDirection = 1f,
            onClick = onNext
        )
        TransportActionButton(
            icon = R.drawable.infinite,
            description = "Repeat",
            tint = if (repeatEnabled) colorPalette.text else colorPalette.textDisabled,
            size = 32,
            hasContainer = false,
            onClick = onRepeat
        )

        }
    }
}

@Composable
private fun TransportActionButton(
    icon: Int,
    description: String,
    tint: Color,
    size: Int = 40,
    height: Int = size,
    iconSize: Dp = 24.dp,
    shape: Shape = CircleShape,
    containerColor: Color? = null,
    hasContainer: Boolean = true,
    animationDirection: Float = 0f,
    onClick: () -> Unit
) {
    val (colorPalette) = LocalAppearance.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )
    val iconOffset = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = size.dp, height = height.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (hasContainer) containerColor ?: colorPalette.background2 else Color.Transparent
            )
            .animatedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                if (animationDirection != 0f) {
                    coroutineScope.launch {
                        iconOffset.snapTo(animationDirection * 10f)
                        iconOffset.animateTo(
                            0f,
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                }
                onClick()
            }
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = description,
            colorFilter = ColorFilter.tint(tint),
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer { translationX = iconOffset.value }
        )
    }
}
