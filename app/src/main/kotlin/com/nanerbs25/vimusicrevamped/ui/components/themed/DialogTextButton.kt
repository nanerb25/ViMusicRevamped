package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium

@Composable
fun DialogTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    val (colorPalette, typography) = LocalAppearance.current

    val textColor = when {
        !enabled -> colorPalette.textDisabled
        primary -> colorPalette.onAccent
        else -> colorPalette.text
    }

    BasicText(
        text = text,
        style = typography.xs.medium.color(textColor),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (primary) colorPalette.accent else colorPalette.background2.copy(alpha = 0.5f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    )
}
