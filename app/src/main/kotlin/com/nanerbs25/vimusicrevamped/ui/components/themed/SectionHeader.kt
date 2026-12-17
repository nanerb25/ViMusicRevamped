package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance

/** Shared section title treatment used across Home, Discover, and Library screens. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    horizontalPadding: Boolean = true,
    isHasStartSpacing: Boolean = true,
) {
    val (palette, typography) = LocalAppearance.current

    val startPadding = if (isHasStartSpacing && horizontalPadding) Dimensions.screenHorizontalPadding else 0.dp
    val endPadding = if (horizontalPadding) Dimensions.screenHorizontalPadding else 0.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimensions.sectionContentSpacing),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = endPadding)
            .padding(top = Dimensions.sectionTopSpacing, bottom = Dimensions.sectionBottomSpacing)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            eyebrow?.takeIf(String::isNotBlank)?.let {
                Text(
                    text = it.uppercase(),
                    style = typography.xxs.copy(
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = title,
                style = typography.m.copy(
                    color = palette.text,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.takeIf(String::isNotBlank)?.let {
                Text(
                    text = it,
                    style = typography.xxs.copy(color = palette.textSecondary),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = typography.xxs.copy(
                        color = palette.accent,
                        fontWeight = FontWeight.Normal,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}
