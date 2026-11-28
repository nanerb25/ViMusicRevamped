package com.nanerbs25.vimusicrevamped.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.NetworkStatus
import com.nanerbs25.vimusicrevamped.utils.rememberNetworkStatus
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.semiBold

@Composable
fun NetworkStatusBanner(modifier: Modifier = Modifier) {
    val networkStatus by rememberNetworkStatus()

    AnimatedVisibility(
        visible = networkStatus != NetworkStatus.Connected,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = if (networkStatus == NetworkStatus.Disconnected) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.tertiaryContainer
            },
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Image(
                    painter = painterResource(
                        if (networkStatus == NetworkStatus.Disconnected) R.drawable.close else R.drawable.alert_circle
                    ),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(
                        if (networkStatus == NetworkStatus.Disconnected) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        }
                    ),
                    modifier = Modifier.size(20.dp)
                )

                BasicText(
                    text = when (networkStatus) {
                        NetworkStatus.Disconnected -> "No internet connection — playback may be limited to cache"
                        NetworkStatus.Slow -> "Slow network connection detected — optimizing quality"
                        else -> ""
                    },
                    style = LocalAppearance.current.typography.xs.semiBold.color(
                        if (networkStatus == NetworkStatus.Disconnected) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        }
                    )
                )
            }
        }
    }
}
