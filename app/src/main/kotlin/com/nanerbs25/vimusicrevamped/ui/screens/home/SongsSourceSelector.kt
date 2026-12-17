package com.nanerbs25.vimusicrevamped.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable

@Composable
fun SongsSourceSelector(
    isLocalSelected: Boolean,
    onSelectOnline: () -> Unit,
    onSelectLocal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val selectedBackground = colorPalette.accent.copy(alpha = if (colorPalette.isDark) 0.34f else 0.18f)

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(CircleShape)
            .background(colorPalette.background1)
            .padding(4.dp)
    ) {
        SourceOption(
            label = "Cached Online Songs",
            selected = !isLocalSelected,
            selectedBackground = selectedBackground,
            onClick = onSelectOnline,
            modifier = Modifier.weight(1f)
        )
        SourceOption(
            label = "Local Music Files",
            selected = isLocalSelected,
            selectedBackground = selectedBackground,
            onClick = onSelectLocal,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SourceOption(
    label: String,
    selected: Boolean,
    selectedBackground: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    BasicText(
        text = label,
        style = typography.xxs.semiBold.center.copy(
            color = if (selected) colorPalette.text else colorPalette.textSecondary
        ),
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) selectedBackground else Color.Transparent)
            .animatedClickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp)
    )
}
