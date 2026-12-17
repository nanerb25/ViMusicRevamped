package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.utils.enableMarqueeTextKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun ScrollingText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    edgeFadeWidth: Dp = 16.dp,
    velocity: Dp = 32.dp,
    initialDelayMillis: Int = 1200,
    repeatDelayMillis: Int = 1200,
    iterations: Int = Int.MAX_VALUE
) {
    val enableMarquee by rememberPreference(enableMarqueeTextKey, true)

    if (!enableMarquee || maxLines > 1) {
        BasicText(
            text = text,
            style = style,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }

    val density = LocalDensity.current
    val velocityPxPerSec = remember(velocity, density) {
        with(density) { velocity.toPx() }
    }

    var containerWidth by remember { mutableIntStateOf(0) }
    var contentWidth by remember { mutableIntStateOf(0) }
    var isScrolling by remember { mutableStateOf(false) }

    val offsetAnim = remember { Animatable(0f) }

    val fadeAlpha by animateFloatAsState(
        targetValue = if (isScrolling && contentWidth > containerWidth) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "marqueeEdgeFade"
    )

    LaunchedEffect(
        text,
        contentWidth,
        containerWidth,
        velocityPxPerSec,
        initialDelayMillis,
        repeatDelayMillis,
        iterations
    ) {
        isScrolling = false
        offsetAnim.snapTo(0f)

        if (containerWidth !in 1..<contentWidth || velocityPxPerSec <= 0f || iterations <= 0) {
            return@LaunchedEffect
        }

        val spacingPx = containerWidth / 3f
        val totalDistancePx = contentWidth + spacingPx
        val durationMillis = ((totalDistancePx / velocityPxPerSec) * 1000f)
            .roundToInt()
            .coerceAtLeast(1)

        if (initialDelayMillis > 0) {
            delay(initialDelayMillis.toLong().milliseconds)
        }

        for (iteration in 0 until iterations) {
            isScrolling = true
            offsetAnim.animateTo(
                targetValue = totalDistancePx,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = LinearEasing
                )
            )
            isScrolling = false
            offsetAnim.snapTo(0f)

            if (iteration < iterations - 1 && repeatDelayMillis > 0) {
                delay(repeatDelayMillis.toLong().milliseconds)
            }
        }
    }

    Layout(
        content = {
            BasicText(
                text = text,
                style = style,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        },
        modifier = modifier
            .clipToBounds()
            .graphicsLayer {
                if (fadeAlpha > 0.001f) {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
            }
            .drawWithContent {
                val offset = offsetAnim.value
                val spacingPx = size.width / 3f
                val totalDistancePx = contentWidth + spacingPx
                val isRtl = layoutDirection == LayoutDirection.Rtl

                if (contentWidth > size.width && offset > 0f) {
                    val firstX = if (isRtl) size.width - contentWidth + offset else -offset
                    translate(left = firstX) {
                        this@drawWithContent.drawContent()
                    }
                    val secondX = if (isRtl) firstX - totalDistancePx else firstX + totalDistancePx
                    if (secondX < size.width && secondX + contentWidth > 0f) {
                        translate(left = secondX) {
                            this@drawWithContent.drawContent()
                        }
                    }
                } else if (isRtl && contentWidth > size.width) {
                    translate(left = size.width - contentWidth) {
                        this@drawWithContent.drawContent()
                    }
                } else {
                    drawContent()
                }

                if (fadeAlpha > 0.001f && edgeFadeWidth > 0.dp && size.width > 0f) {
                    val fadePx = edgeFadeWidth.toPx().coerceAtMost(size.width / 2f)
                    if (fadePx > 0f) {
                        val fadeFraction = (fadePx / size.width).coerceIn(0f, 0.5f)
                        val edgeColor = Color.Black.copy(alpha = 1f - fadeAlpha)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0.0f to edgeColor,
                                fadeFraction to Color.Black,
                                1f - fadeFraction to Color.Black,
                                1.0f to edgeColor
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
            }
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(
            constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
        )
        contentWidth = placeable.width
        val layoutWidth = constraints.constrainWidth(placeable.width)
        val layoutHeight = constraints.constrainHeight(placeable.height)
        containerWidth = layoutWidth
        layout(layoutWidth, layoutHeight) {
            placeable.place(0, 0)
        }
    }
}