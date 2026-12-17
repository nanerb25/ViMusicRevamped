package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance

@Composable
fun Switch(
    isChecked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    val (colorPalette) = LocalAppearance.current

    Switch(
        checked = isChecked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colorPalette.onAccent,
            checkedTrackColor = colorPalette.accent,
            checkedBorderColor = colorPalette.accent,
            uncheckedThumbColor = colorPalette.textDisabled,
            uncheckedTrackColor = colorPalette.background1,
            uncheckedBorderColor = colorPalette.textDisabled
        ),
        modifier = modifier
    )
}
