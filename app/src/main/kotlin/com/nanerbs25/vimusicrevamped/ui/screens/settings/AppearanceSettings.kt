package com.nanerbs25.vimusicrevamped.ui.screens.settings

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteMode
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteName
import com.nanerbs25.vimusicrevamped.enums.ThumbnailRoundness
import com.nanerbs25.vimusicrevamped.enums.UiScale
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.colorPaletteModeKey
import com.nanerbs25.vimusicrevamped.utils.colorPaletteNameKey
import com.nanerbs25.vimusicrevamped.utils.enableMarqueeTextKey
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid13
import com.nanerbs25.vimusicrevamped.utils.isShowingThumbnailInLockscreenKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.thumbnailRoundnessKey
import com.nanerbs25.vimusicrevamped.utils.uiScaleKey
import com.nanerbs25.vimusicrevamped.enums.AppFont
import com.nanerbs25.vimusicrevamped.utils.appFontKey

@ExperimentalAnimationApi
@Composable
fun AppearanceSettings(onBack: () -> Unit = {}) {
    val (colorPalette) = LocalAppearance.current

    var colorPaletteName by rememberPreference(colorPaletteNameKey, ColorPaletteName.Dynamic)
    var colorPaletteMode by rememberPreference(colorPaletteModeKey, ColorPaletteMode.System)
    var enableMarqueeText by rememberPreference(enableMarqueeTextKey, true)
    var thumbnailRoundness by rememberPreference(
        thumbnailRoundnessKey,
        ThumbnailRoundness.Heavy
    )
    var uiScale by rememberPreference(uiScaleKey, UiScale.Default)
    var appFont by rememberPreference(appFontKey, AppFont.Montserrat)
    var isShowingThumbnailInLockscreen by rememberPreference(
        isShowingThumbnailInLockscreenKey,
        false
    )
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

            SettingsEntryGroupText(title = "Colors")
            SettingsCardGroup {
                EnumValueSelectorSettingsEntry(
                    title = "Theme",
                    selectedValue = colorPaletteName,
                    onValueSelected = { colorPaletteName = it }
                )
                SettingsDivider()
                EnumValueSelectorSettingsEntry(
                    title = "Theme mode",
                    selectedValue = colorPaletteMode,
                    isEnabled = colorPaletteName != ColorPaletteName.PureBlack,
                    onValueSelected = { colorPaletteMode = it }
                )
            }

            SettingsGroupSpacer()

            SettingsEntryGroupText(title = "Shapes & Layout")
            SettingsCardGroup {
                EnumValueSelectorSettingsEntry(
                    title = "Thumbnail roundness",
                    selectedValue = thumbnailRoundness,
                    onValueSelected = { thumbnailRoundness = it },
                    trailingContent = {
                        Spacer(
                            modifier = Modifier
                                .border(width = 1.dp, color = colorPalette.accent, shape = thumbnailRoundness.shape())
                                .background(color = colorPalette.background0, shape = thumbnailRoundness.shape())
                                .size(36.dp)
                        )
                    }
                )
                SettingsDivider()
                EnumValueSelectorSettingsEntry(
                    title = "UI scale (DPI)",
                    selectedValue = uiScale,
                    onValueSelected = { uiScale = it }
                )
            }

            SettingsGroupSpacer()

            SettingsEntryGroupText(title = "Text")
            SettingsCardGroup {
                SwitchSettingEntry(
                    title = "Scrolling title marquee",
                    text = "Scroll long song titles and header text smoothly",
                    isChecked = enableMarqueeText,
                    onCheckedChange = { enableMarqueeText = it }
                )
                SettingsDivider()
                EnumValueSelectorSettingsEntry(
                    title = "App font",
                    selectedValue = appFont,
                    onValueSelected = { appFont = it },
                    valueText = { it.label }
                )
            }

            if (!isAtLeastAndroid13) {
                SettingsGroupSpacer()

                SettingsEntryGroupText(title = "Lockscreen")
                SettingsCardGroup {
                    SwitchSettingEntry(
                        title = "Show song cover",
                        text = "Use the playing song cover as the lockscreen wallpaper",
                        isChecked = isShowingThumbnailInLockscreen,
                        onCheckedChange = { isShowingThumbnailInLockscreen = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }

        SettingsTopAppBar(
            title = "Appearance",
            onBack = onBack,
            topInset = topInset,
            scrollState = scrollState
        )
    }
}
