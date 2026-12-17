package com.nanerbs25.vimusicrevamped.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.audiofx.AudioEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.enums.DefaultVideoPlaybackMode
import com.nanerbs25.vimusicrevamped.enums.PlayerControlsAppearance
import com.nanerbs25.vimusicrevamped.enums.YouTubePlaybackClient
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.defaultVideoPlaybackModeKey
import com.nanerbs25.vimusicrevamped.utils.experimentalVideoPlaybackKey
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid6
import com.nanerbs25.vimusicrevamped.utils.isWavySeekBarEnabledKey
import com.nanerbs25.vimusicrevamped.utils.persistentQueueKey
import com.nanerbs25.vimusicrevamped.utils.playerControlsAppearanceKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.resumePlaybackWhenDeviceConnectedKey
import com.nanerbs25.vimusicrevamped.utils.skipSilenceKey
import com.nanerbs25.vimusicrevamped.utils.toast
import com.nanerbs25.vimusicrevamped.utils.volumeNormalizationKey
import com.nanerbs25.vimusicrevamped.utils.youtubePlaybackClientKey

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi

@OptIn(UnstableApi::class)
@ExperimentalAnimationApi
@Composable
fun PlayerSettings(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val (colorPalette) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current

    var persistentQueue by rememberPreference(persistentQueueKey, false)
    var experimentalVideoPlayback by rememberPreference(experimentalVideoPlaybackKey, false)
    var isWavySeekBarEnabled by rememberPreference(isWavySeekBarEnabledKey, false)
    var resumePlaybackWhenDeviceConnected by rememberPreference(
        resumePlaybackWhenDeviceConnectedKey,
        false
    )
    var skipSilence by rememberPreference(skipSilenceKey, false)
    var volumeNormalization by rememberPreference(volumeNormalizationKey, false)
    var youtubePlaybackClient by rememberPreference(
        youtubePlaybackClientKey,
        YouTubePlaybackClient.Auto
    )
    var defaultVideoPlaybackMode by rememberPreference(
        defaultVideoPlaybackModeKey,
        DefaultVideoPlaybackMode.Video
    )
    var controlsAppearance by rememberPreference(
        playerControlsAppearanceKey,
        PlayerControlsAppearance.Expressive
    )

    val activityResultLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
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

            SettingsEntryGroupText(title = "Player")
            SettingsCardGroup {
                EnumValueSelectorSettingsEntry(
                    title = "Player controls",
                    selectedValue = controlsAppearance,
                    onValueSelected = { controlsAppearance = it },
                    valueText = { it.label }
                )
                SettingsDivider()
                SwitchSettingEntry(
                    title = "Persistent queue",
                    text = "Save and restore playing songs",
                    isChecked = persistentQueue,
                    onCheckedChange = { persistentQueue = it }
                )
                SettingsDivider()
                SwitchSettingEntry(
                    title = "Wavy seek bar",
                    text = "Use legacy wavy seek bar animation instead of Material 3 seek bar",
                    isChecked = isWavySeekBarEnabled,
                    onCheckedChange = { isWavySeekBarEnabled = it }
                )
                SettingsDivider()
                EnumValueSelectorSettingsEntry(
                    title = "YouTube playback client",
                    selectedValue = youtubePlaybackClient,
                    onValueSelected = { youtubePlaybackClient = it },
                    valueText = { it.label }
                )
                SettingsDivider()
                SwitchSettingEntry(
                    title = "Experimental video playback",
                    text = "Enable video playback capabilities and mode switcher controls",
                    isChecked = experimentalVideoPlayback,
                    onCheckedChange = { experimentalVideoPlayback = it }
                )
                SettingsDivider()
                EnumValueSelectorSettingsEntry(
                    title = "Default video playback mode",
                    selectedValue = defaultVideoPlaybackMode,
                    onValueSelected = { defaultVideoPlaybackMode = it },
                    valueText = { it.label }
                )
                if (isAtLeastAndroid6) {
                    SettingsDivider()
                    SwitchSettingEntry(
                        title = "Resume playback",
                        text = "When a wired or bluetooth device is connected",
                        isChecked = resumePlaybackWhenDeviceConnected,
                        onCheckedChange = { resumePlaybackWhenDeviceConnected = it }
                    )
                }
            }

            SettingsDescription(
                text = "Auto playback client uses the existing automatic fallback. Choose a client to use it directly."
            )

            SettingsGroupSpacer()

            SettingsEntryGroupText(title = "Audio")
            SettingsCardGroup {
                SwitchSettingEntry(
                    title = "Skip silence",
                    text = "Skip silent parts during playback",
                    isChecked = skipSilence,
                    onCheckedChange = { skipSilence = it }
                )
                SettingsDivider()
                SwitchSettingEntry(
                    title = "Loudness normalization",
                    text = "Adjust the volume to a fixed level",
                    isChecked = volumeNormalization,
                    onCheckedChange = { volumeNormalization = it }
                )
                SettingsDivider()
                SettingsEntry(
                    title = "Equalizer",
                    text = "Interact with the system equalizer",
                    onClick = {
                        val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                            putExtra(AudioEffect.EXTRA_AUDIO_SESSION, binder?.player?.audioSessionId)
                            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                        }

                        try {
                            activityResultLauncher.launch(intent)
                        } catch (e: ActivityNotFoundException) {
                            context.toast("Couldn't find an application to equalize audio")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
        }

        SettingsTopAppBar(
            title = "Player & Audio",
            onBack = onBack,
            topInset = topInset,
            scrollState = scrollState
        )
    }
}
