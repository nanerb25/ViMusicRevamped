package com.nanerbs25.vimusicrevamped.ui.components

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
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
    barHeight: Dp = 10.dp,
    scrubberColor: Color = color,
    scrubberRadius: Dp = 12.dp,
    shape: Shape = CircleShape,
    drawSteps: Boolean = false,
    isActive: Boolean = true,
    isWavy: Boolean = false
) {
    val isDragging = remember {
        MutableTransitionState(false)
    }

    val transition = updateTransition(transitionState = isDragging, label = null)
    val currentBarHeight by transition.animateDp(label = "") { if (it) 12.dp else barHeight }

    val progress = if (maximumValue <= minimumValue) {
        0f
    } else {
        ((value.toFloat() - minimumValue) / (maximumValue - minimumValue))
            .coerceIn(0f, 1f)
    }

    if (isWavy) {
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
                            onDragStart(
                                (offset.x / size.width * (maximumValue - minimumValue) + minimumValue)
                                    .roundToLong()
                                    .coerceIn(minimumValue, maximumValue)
                            )
                        },
                        onTap = {
                            onDragEnd()
                        }
                    )
                }
                .padding(horizontal = scrubberRadius)
                .height(scrubberRadius * 2f),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Spacer(
                modifier = Modifier
                    .height(3.dp)
                    .fillMaxWidth()
                    .background(color = backgroundColor, shape = shape)
            )

            WavySeekBarWave(
                progress = progress,
                isActive = isActive,
                barHeight = 3.dp,
                color = color
            )

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(scrubberRadius * 2f)
                    .drawBehind {
                        val progressWidth = size.width * progress
                        val centerY = size.height / 2f
                        val handleWidth = 3.dp.toPx()
                        val handleHeight = 16.dp.toPx()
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

    // New M3 Expressive Seekbar
    Canvas(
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
                        onDragStart(
                            (offset.x / size.width * (maximumValue - minimumValue) + minimumValue)
                                .roundToLong()
                                .coerceIn(minimumValue, maximumValue)
                        )
                    },
                    onTap = {
                        onDragEnd()
                    }
                )
            }
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val centerY = size.height / 2f
        val trackPx = currentBarHeight.toPx()
        val cornerRadius = CornerRadius(trackPx / 2f, trackPx / 2f)

        val handleWidth = 4.dp.toPx()
        val handleHeight = 24.dp.toPx()
        val gap = 6.dp.toPx()

        val progressX = size.width * progress

        // 1. Active Track (Left)
        val activeWidth = (progressX - gap / 2f).coerceAtLeast(0f)
        if (activeWidth > 0f) {
            drawRoundRect(
                color = color,
                topLeft = Offset(0f, centerY - trackPx / 2f),
                size = Size(activeWidth, trackPx),
                cornerRadius = cornerRadius
            )
        }

        // 2. Inactive Track (Right)
        val inactiveStart = (progressX + gap / 2f).coerceAtMost(size.width)
        val inactiveWidth = (size.width - inactiveStart).coerceAtLeast(0f)
        if (inactiveWidth > 0f) {
            drawRoundRect(
                color = backgroundColor,
                topLeft = Offset(inactiveStart, centerY - trackPx / 2f),
                size = Size(inactiveWidth, trackPx),
                cornerRadius = cornerRadius
            )

            // Small end dot inside inactive track end
            val dotRadius = 2.dp.toPx()
            drawCircle(
                color = color.copy(alpha = 0.5f),
                radius = dotRadius,
                center = Offset(size.width - trackPx / 2f, centerY)
            )
        }

        // 3. Vertical Handle Scrubber
        val handleX = (progressX - handleWidth / 2f).coerceIn(0f, size.width - handleWidth)
        drawRoundRect(
            color = scrubberColor,
            topLeft = Offset(handleX, centerY - handleHeight / 2f),
            size = Size(handleWidth, handleHeight),
            cornerRadius = CornerRadius(handleWidth / 2f, handleWidth / 2f)
        )
    }
}

@Composable
private fun WavySeekBarWave(
    progress: Float,
    isActive: Boolean,
    barHeight: Dp,
    color: Color,
) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition()
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * kotlin.math.PI).toFloat(),
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 1300, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        )
    )

    val wavePath = remember { androidx.compose.ui.graphics.Path() }

    Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        val progressWidth = size.width * progress
        if (progressWidth <= 0f) return@Canvas
        val centerY = size.height / 2f
        val amplitude = if (isActive) 1.5.dp.toPx() else 0f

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
