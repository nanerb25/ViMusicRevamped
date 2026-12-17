package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.medium

@Composable
fun DialogTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    val appearance = LocalAppearance.current
    val colorPalette = appearance.colorPalette
    val labelStyle = appearance.typography.xs.medium
    val contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)

    if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.buttonColors(
                containerColor = colorPalette.accent,
                contentColor = colorPalette.onAccent,
                disabledContainerColor = colorPalette.background2.copy(alpha = 0.35f),
                disabledContentColor = colorPalette.textDisabled
            ),
            modifier = modifier
        ) {
            Text(
                text = text,
                style = labelStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colorPalette.background2.copy(alpha = 0.5f),
                contentColor = colorPalette.text,
                disabledContainerColor = colorPalette.background2.copy(alpha = 0.25f),
                disabledContentColor = colorPalette.textDisabled
            ),
            modifier = modifier
        ) {
            Text(
                text = text,
                style = labelStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}