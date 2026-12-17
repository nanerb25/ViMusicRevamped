package com.nanerbs25.vimusicrevamped.ui.screens.settings

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.BuildConfig
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance

@ExperimentalAnimationApi
@Composable
fun About(onBack: () -> Unit = {}) {
    val (colorPalette) = LocalAppearance.current
    val uriHandler = LocalUriHandler.current
    val scrollState = rememberScrollState()
    val topInset = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()

    Box(
        modifier = Modifier
            .background(colorPalette.background0)
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    LocalPlayerAwareWindowInsets.current
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
                        .asPaddingValues()
                )
        ) {
            Spacer(modifier = Modifier.height(topInset + 132.dp))

            SettingsDescription(text = "v${BuildConfig.VERSION_NAME} by Nanerbs25 and by vfsfitvnm (old dev).")

            SettingsEntryGroupText(title = "Social")
            SettingsCardGroup {
                SettingsEntry(
                    title = "GitHub",
                    text = "View the source code",
                    onClick = {
                        uriHandler.openUri("https://github.com/nanerb25/ViMusicRevamped")
                    }
                )
            }

            SettingsGroupSpacer()

            SettingsEntryGroupText(title = "Troubleshooting")
            SettingsCardGroup {
                SettingsEntry(
                    title = "Report an issue",
                    text = "You will be redirected to GitHub",
                    onClick = {
                        uriHandler.openUri("https://github.com/nanerb25/ViMusicRevamped/issues/new?assignees=&labels=bug&template=bug_report.yaml")
                    }
                )
                SettingsDivider()
                SettingsEntry(
                    title = "Request a feature or suggest an idea",
                    text = "You will be redirected to GitHub",
                    onClick = {
                        uriHandler.openUri("https://github.com/nanerb25/ViMusicRevamped/issues/new?assignees=&labels=enhancement&template=feature_request.yaml")
                    }
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
        }

        SettingsTopAppBar(
            title = "About",
            onBack = onBack,
            topInset = topInset,
            scrollState = scrollState
        )
    }
}
