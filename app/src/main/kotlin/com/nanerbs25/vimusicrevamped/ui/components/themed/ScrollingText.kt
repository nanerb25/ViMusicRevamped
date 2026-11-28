package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.utils.enableMarqueeTextKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ScrollingText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    val enableMarquee by rememberPreference(enableMarqueeTextKey, true)
    BasicText(
        text = text,
        style = style,
        maxLines = maxLines,
        overflow = if (enableMarquee) TextOverflow.Clip else TextOverflow.Ellipsis,
        modifier = modifier.then(
            if (enableMarquee) {
                Modifier.basicMarquee(
                    iterations = Int.MAX_VALUE,
                    velocity = 30.dp
                )
            } else {
                Modifier
            }
        )
    )
}
