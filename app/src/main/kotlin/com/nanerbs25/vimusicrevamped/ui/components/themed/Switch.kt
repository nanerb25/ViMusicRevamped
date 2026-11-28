package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance

@Composable
fun Switch(
    isChecked: Boolean,
    modifier: Modifier = Modifier,
) {
    val (colorPalette) = LocalAppearance.current

    val transition = updateTransition(targetState = isChecked, label = "M3Switch")

    val trackColor by transition.animateColor(
        transitionSpec = { tween(durationMillis = 200) },
        label = "M3SwitchTrackColor"
    ) { checked ->
        if (checked) colorPalette.accent else colorPalette.background1
    }

    val outlineColor by transition.animateColor(
        transitionSpec = { tween(durationMillis = 200) },
        label = "M3SwitchOutlineColor"
    ) { checked ->
        if (checked) colorPalette.accent else colorPalette.textDisabled
    }

    val thumbColor by transition.animateColor(
        transitionSpec = { tween(durationMillis = 200) },
        label = "M3SwitchThumbColor"
    ) { checked ->
        if (checked) colorPalette.onAccent else colorPalette.textDisabled
    }

    val thumbRadius by transition.animateDp(
        transitionSpec = { tween(durationMillis = 200) },
        label = "M3SwitchThumbRadius"
    ) { checked ->
        if (checked) 12.dp else 8.dp
    }

    val thumbOffset by transition.animateDp(
        transitionSpec = { tween(durationMillis = 200) },
        label = "M3SwitchThumbOffset"
    ) { checked ->
        if (checked) 36.dp else 16.dp
    }

    Canvas(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
    ) {
        val cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())

        // Track fill
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
            cornerRadius = cornerRadius
        )

        // Track outline for unchecked state
        if (!isChecked) {
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset.Zero,
                size = Size(size.width, size.height),
                cornerRadius = cornerRadius,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Thumb
        drawCircle(
            color = thumbColor,
            radius = thumbRadius.toPx(),
            center = Offset(x = thumbOffset.toPx(), y = size.height / 2f)
        )
    }
}
