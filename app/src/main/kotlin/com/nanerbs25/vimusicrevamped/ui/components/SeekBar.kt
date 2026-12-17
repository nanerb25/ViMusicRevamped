package com.nanerbs25.vimusicrevamped.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToLong

@Composable
fun SeekBar(
    value: Long,
    minimumValue: Long,
    maximumValue: Long,
    onDragStart: (Long) -> Unit,
    onDrag: (Long) -> Unit,
    onDragEnd: () -> Unit,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") barHeight: Dp = 10.dp,
    scrubberColor: Color = color,
    @Suppress("UNUSED_PARAMETER") scrubberRadius: Dp = 12.dp,
    shape: Shape = CircleShape,
    @Suppress("UNUSED_PARAMETER") drawSteps: Boolean = false,
    isActive: Boolean = true,
    isWavy: Boolean = false
) {
    val rawProgress = if (maximumValue <= minimumValue) {
        0f
    } else {
        ((value.toFloat() - minimumValue) / (maximumValue - minimumValue)).coerceIn(0f, 1f)
    }

    if (isWavy) {
        val isDragging = remember {
            MutableTransitionState(false)
        }
        val transition = rememberTransition(transitionState = isDragging, label = "WavyDragTransition")
        val handleScale by transition.animateFloat(label = "HandleScale") { if (it) 1.25f else 1.0f }
        val currentBarHeight by transition.animateDp(label = "BarHeight") { if (it) 5.dp else 3.dp }

        val animatedProgress by animateFloatAsState(
            targetValue = rawProgress,
            animationSpec = if (isDragging.targetState) snap() else tween(durationMillis = 250, easing = FastOutSlowInEasing),
            label = "WavySeekBarProgressAnimation"
        )
        val progress = if (isDragging.targetState) rawProgress else animatedProgress

        Box(
            modifier = modifier
                .pointerInput(minimumValue, maximumValue) {
                    if (maximumValue <= minimumValue) return@pointerInput

                    var acc = 0f

                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging.targetState = true
                            val startingPosition = (
                                offset.x / size.width * (maximumValue - minimumValue) + minimumValue
                            ).roundToLong().coerceIn(minimumValue, maximumValue)
                            onDragStart(startingPosition)
                        },
                        onHorizontalDrag = { _, delta ->
                            acc += delta / size.width * (maximumValue - minimumValue)

                            if (acc !in -1f..1f) {
                                onDrag(acc.toLong())
                                acc -= acc.toLong()
                            }
                        },
                        onDragEnd = {
                            isDragging.targetState = false
                            acc = 0f
                            onDragEnd()
                        },
                        onDragCancel = {
                            isDragging.targetState = false
                            acc = 0f
                            onDragEnd()
                        }
                    )
                }
                .pointerInput(minimumValue, maximumValue) {
                    if (maximumValue <= minimumValue) return@pointerInput

                    detectTapGestures(
                        onPress = { offset ->
                            isDragging.targetState = true
                            onDragStart(
                                (offset.x / size.width * (maximumValue - minimumValue) + minimumValue)
                                    .roundToLong()
                                    .coerceIn(minimumValue, maximumValue)
                            )
                            tryAwaitRelease()
                            isDragging.targetState = false
                        },
                        onTap = {
                            onDragEnd()
                        }
                    )
                }
                .padding(horizontal = 8.dp)
                .height(28.dp),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Spacer(
                modifier = Modifier
                    .height(currentBarHeight)
                    .fillMaxWidth()
                    .background(color = backgroundColor, shape = shape)
            )

            WavySeekBarWave(
                progress = progress,
                isActive = isActive,
                barHeight = currentBarHeight,
                color = color
            )

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .drawBehind {
                        val progressWidth = size.width * progress
                        val centerY = size.height / 2f
                        val handleWidth = (4.dp * handleScale).toPx()
                        val handleHeight = (20.dp * handleScale).toPx()
                        val handleX = (progressWidth - handleWidth / 2f)
                            .coerceIn(0f, (size.width - handleWidth).coerceAtLeast(0f))
                        drawRoundRect(
                            color = scrubberColor,
                            topLeft = Offset(handleX, centerY - handleHeight / 2f),
                            size = Size(handleWidth, handleHeight),
                            cornerRadius = CornerRadius(handleWidth / 2f)
                        )
                    }
            )
        }
        return
    }

    val targetProgress = if (maximumValue <= minimumValue) {
        0f
    } else {
        ((value.toFloat() - minimumValue) / (maximumValue - minimumValue)).coerceIn(0f, 1f)
    }

    val sliderState = rememberSliderState(
        value = targetProgress
    )

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (sliderState.isDragging) snap() else tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "SeekBarProgressAnimation"
    )

    if (!sliderState.isDragging) {
        sliderState.value = animatedProgress
    }

    var isDraggingLocally by remember { mutableStateOf(false) }

    Slider(
        state = sliderState,
        onValueChange = { newProgress ->
            sliderState.value = newProgress
            if (maximumValue > minimumValue) {
                val newValue = (newProgress * (maximumValue - minimumValue) + minimumValue)
                    .roundToLong()
                    .coerceIn(minimumValue, maximumValue)

                if (sliderState.isDragging) {
                    if (!isDraggingLocally) {
                        isDraggingLocally = true
                        onDragStart(newValue)
                    } else {
                        onDrag(newValue - value)
                    }
                } else {
                    onDragStart(newValue)
                    onDragEnd()
                }
            }
        },
        onValueChangeFinished = {
            if (isDraggingLocally) {
                isDraggingLocally = false
                onDragEnd()
            }
        },
        colors = SliderDefaults.colors(
            thumbColor = scrubberColor,
            activeTrackColor = color,
            inactiveTrackColor = backgroundColor
        ),
        modifier = modifier
    )
}

@Composable
private fun WavySeekBarWave(
    progress: Float,
    isActive: Boolean,
    barHeight: Dp,
    color: Color,
) {
    val density = LocalDensity.current
    val transition = rememberInfiniteTransition(label = "WavyWaveAnimation")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WavePhase"
    )

    val targetAmplitude = with(density) { if (isActive) 1.5.dp.toPx() else 0f }
    val animatedAmplitude by animateFloatAsState(
        targetValue = targetAmplitude,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "WavyAmplitudeAnimation"
    )

    val wavePath = remember { androidx.compose.ui.graphics.Path() }

    Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        val progressWidth = size.width * progress
        if (progressWidth <= 0f) return@Canvas
        val centerY = size.height / 2f
        val amplitude = animatedAmplitude

        wavePath.reset()
        wavePath.moveTo(0f, centerY + kotlin.math.sin(wavePhase) * amplitude)
        var x = 2f
        while (x < progressWidth) {
            wavePath.lineTo(x, centerY + kotlin.math.sin(x / 12f + wavePhase) * amplitude)
            x += 2f
        }
        wavePath.lineTo(progressWidth, centerY + kotlin.math.sin(progressWidth / 12f + wavePhase) * amplitude)

        drawPath(
            path = wavePath,
            color = color,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = barHeight.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )
    }
}
