package com.nanerbs25.vimusicrevamped.ui.components

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance

@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = LocalAppearance.current.colorPalette.accent,
    strokeWidth: Dp = 2.dp,
    trackColor: Color = LocalAppearance.current.colorPalette.background1,
    strokeCap: StrokeCap = StrokeCap.Square
) {
    CircularProgressIndicator(
        modifier = modifier,
        color = color,
        strokeWidth = strokeWidth,
        trackColor = trackColor,
        strokeCap = strokeCap
    )
}

@Composable
fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = LocalAppearance.current.colorPalette.accent,
    trackColor: Color = LocalAppearance.current.colorPalette.background1,
    strokeCap: StrokeCap = StrokeCap.Square
) {
    LinearProgressIndicator(
        modifier = modifier,
        color = color,
        trackColor = trackColor,
        strokeCap = strokeCap
    )
}
