package com.nanerbs25.vimusicrevamped.ui.screens.settings

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.nanerbs25.vimusicrevamped.BuildConfig
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.secondary

@ExperimentalAnimationApi
@Composable
fun About() {
    val (colorPalette, typography) = LocalAppearance.current
    val uriHandler = LocalUriHandler.current
    val scrollState = rememberScrollState()
    val topInset = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()

    Column(
        modifier = Modifier
            .background(colorPalette.background0)
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Start)
                    .asPaddingValues()
            )
    ) {
        Header(title = "About", scrollState = scrollState, topInset = topInset)

        SettingsDescription(text = "v${BuildConfig.VERSION_NAME} by Nanerbs25 and by vfsfitvnm(old dev).",)

        SettingsEntryGroupText(title = "SOCIAL")

        SettingsEntry(
            title = "GitHub",
            text = "View the source code",
            onClick = {
                uriHandler.openUri("https://github.com/nanerb25/ViMusicRevamped")
            }
        )

        SettingsGroupSpacer()

        SettingsEntryGroupText(title = "TROUBLESHOOTING")

        SettingsEntry(
            title = "Report an issue",
            text = "You will be redirected to GitHub",
            onClick = {
                uriHandler.openUri("https://github.com/nanerb25/ViMusicRevamped/issues/new?assignees=&labels=bug&template=bug_report.yaml")
            }
        )

        SettingsEntry(
            title = "Request a feature or suggest an idea",
            text = "You will be redirected to GitHub",
            onClick = {
                uriHandler.openUri("https://github.com/nanerb25/ViMusicRevamped/issues/new?assignees=&labels=enhancement&template=feature_request.yaml")
            }
        )
    }
}
