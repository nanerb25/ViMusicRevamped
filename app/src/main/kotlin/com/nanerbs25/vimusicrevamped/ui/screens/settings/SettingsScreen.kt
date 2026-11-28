package com.nanerbs25.vimusicrevamped.ui.screens.settings

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.with
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import it.vfsfitvnm.compose.routing.RouteHandler
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.R
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.Scaffold
import com.nanerbs25.vimusicrevamped.ui.components.themed.Switch
import com.nanerbs25.vimusicrevamped.ui.components.themed.ValueSelectorDialog
import com.nanerbs25.vimusicrevamped.ui.screens.globalRoutes
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun SettingsScreen() {
    val saveableStateHolder = rememberSaveableStateHolder()
    var destination by rememberSaveable { mutableStateOf(SettingsDestination.Home) }

    if (destination != SettingsDestination.Home) {
        BackHandler {
            destination = SettingsDestination.Home
        }
    }

    RouteHandler(listenToGlobalEmitter = true) {
        globalRoutes()

        host {
            Scaffold(
                topIconButtonId = if (destination == SettingsDestination.Home) null else R.drawable.chevron_back,
                onTopIconButtonClick = {
                    if (destination == SettingsDestination.Home) pop() else destination = SettingsDestination.Home
                },
                tabIndex = 0,
                onTabChanged = {},
                tabColumnContent = {},
                showTabs = false,
                content = { _ ->
                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = {
                            (fadeIn(tween(200)) + scaleIn(initialScale = 0.98f, animationSpec = tween(200))) with
                                fadeOut(tween(150))
                        }
                    ) { page ->
                        saveableStateHolder.SaveableStateProvider(page.name) {
                            when (page) {
                                SettingsDestination.Home -> SettingsHomePage(
                                    onNavigate = { destination = it }
                                )
                                SettingsDestination.Appearance -> AppearanceSettings()
                                SettingsDestination.Player -> PlayerSettings()
                                SettingsDestination.Cache -> CacheSettings()
                                SettingsDestination.Database -> DatabaseSettings()
                                SettingsDestination.Other -> OtherSettings()
                                SettingsDestination.About -> About()
                            }
                        }
                    }
                }
            )
        }
    }
}

private enum class SettingsDestination {
    Home,
    Appearance,
    Player,
    Cache,
    Database,
    Other,
    About
}

@Composable
private fun SettingsHomePage(onNavigate: (SettingsDestination) -> Unit) {
    val (colorPalette, typography) = LocalAppearance.current
    val scrollState = rememberScrollState()
    val topInset = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val expandedHeaderHeight = Dimensions.headerHeight

    Column(
        modifier = Modifier
            .background(colorPalette.background0)
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
                    .asPaddingValues()
            )
    ) {
        Header(
            title = "Settings",
            scrollState = scrollState,
            topInset = topInset,
            expandedHeight = expandedHeaderHeight
        )

        SettingsMenuSection(title = "General")
        SettingsMenuCard(
            title = "Appearance",
            summary = "Theme, colors and thumbnail style",
            icon = R.drawable.color_palette,
            onClick = { onNavigate(SettingsDestination.Appearance) }
        )
        SettingsMenuCard(
            title = "Player",
            summary = "Controls and audio behavior",
            icon = R.drawable.play,
            onClick = { onNavigate(SettingsDestination.Player) }
        )
        SettingsMenuCard(
            title = "Other",
            summary = "Playback and app options",
            icon = R.drawable.shapes,
            onClick = { onNavigate(SettingsDestination.Other) }
        )

        SettingsMenuSection(title = "Storage")
        SettingsMenuCard(
            title = "Cache",
            summary = "Image and audio storage limits",
            icon = R.drawable.server,
            onClick = { onNavigate(SettingsDestination.Cache) }
        )
        SettingsMenuCard(
            title = "Database",
            summary = "Back up and manage app data",
            icon = R.drawable.server,
            onClick = { onNavigate(SettingsDestination.Database) }
        )

        SettingsMenuSection(title = "About app")
        SettingsMenuCard(
            title = "About",
            summary = "Version, credits and links",
            icon = R.drawable.information,
            onClick = { onNavigate(SettingsDestination.About) }
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsMenuSection(title: String) {
    val (colorPalette, typography) = LocalAppearance.current
    BasicText(
        text = title,
        style = typography.m.semiBold.copy(color = colorPalette.accent),
        modifier = Modifier.padding(start = 24.dp, top = 28.dp, bottom = 12.dp)
    )
}

@Composable
private fun SettingsMenuCard(
    title: String,
    summary: String,
    icon: Int,
    onClick: () -> Unit
) {
    val (colorPalette, typography) = LocalAppearance.current

    androidx.compose.material3.Card(
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = colorPalette.background1
        ),
        shape = RoundedCornerShape(20.dp),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colorPalette.accent.copy(alpha = 0.16f))
            ) {
                Image(
                    painter = painterResource(icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorPalette.accent),
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = title,
                    style = typography.m.semiBold.copy(color = colorPalette.text)
                )
                BasicText(
                    text = summary,
                    style = typography.xs.secondary
                )
            }

            Image(
                painter = painterResource(R.drawable.chevron_forward),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
inline fun <reified T : Enum<T>> EnumValueSelectorSettingsEntry(
    title: String,
    selectedValue: T,
    crossinline onValueSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    crossinline valueText: (T) -> String = Enum<T>::name,
    noinline trailingContent: (@Composable () -> Unit)? = null
) {
    ValueSelectorSettingsEntry(
        title = title,
        selectedValue = selectedValue,
        values = enumValues<T>().toList(),
        onValueSelected = onValueSelected,
        modifier = modifier,
        isEnabled = isEnabled,
        valueText = valueText,
        trailingContent = trailingContent,
    )
}

@Composable
inline fun <T> ValueSelectorSettingsEntry(
    title: String,
    selectedValue: T,
    values: List<T>,
    crossinline onValueSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    crossinline valueText: (T) -> String = { it.toString() },
    noinline trailingContent: (@Composable () -> Unit)? = null
) {
    var isShowingDialog by remember {
        mutableStateOf(false)
    }

    if (isShowingDialog) {
        ValueSelectorDialog(
            onDismiss = { isShowingDialog = false },
            title = title,
            selectedValue = selectedValue,
            values = values,
            onValueSelected = onValueSelected,
            valueText = valueText
        )
    }

    SettingsEntry(
        title = title,
        text = valueText(selectedValue),
        modifier = modifier,
        isEnabled = isEnabled,
        onClick = { isShowingDialog = true },
        trailingContent = trailingContent
    )
}

@Composable
fun SwitchSettingEntry(
    title: String,
    text: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current

    SettingsEntry(
        title = title,
        text = text,
        isEnabled = isEnabled,
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onCheckedChange(!isChecked)
        },
        trailingContent = { Switch(isChecked = isChecked) },
        modifier = modifier
    )
}

@Composable
fun SettingsEntry(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    isEnabled: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val (colorPalette, typography) = LocalAppearance.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clickable(enabled = isEnabled, onClick = onClick)
            .alpha(if (isEnabled) 1f else 0.5f)
            .padding(start = 8.dp)
            .padding(all = 14.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
        ) {
            BasicText(
                text = title,
                style = typography.xs.semiBold.copy(color = colorPalette.text),
            )

            BasicText(
                text = text,
                style = typography.xs.semiBold.copy(color = colorPalette.textSecondary),
            )
        }

        trailingContent?.invoke()
    }
}

@Composable
fun SettingsDescription(
    text: String,
    modifier: Modifier = Modifier,
) {
    val (_, typography) = LocalAppearance.current

    BasicText(
        text = text,
        style = typography.xxs.secondary,
        modifier = modifier
            .padding(start = 8.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    )
}

@Composable
fun ImportantSettingsDescription(
    text: String,
    modifier: Modifier = Modifier,
) {
    val (colorPalette, typography) = LocalAppearance.current

    BasicText(
        text = text,
        style = typography.xxs.semiBold.color(colorPalette.red),
        modifier = modifier
            .padding(start = 8.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsEntryGroupText(
    title: String,
    modifier: Modifier = Modifier,
) {
    val (colorPalette, typography) = LocalAppearance.current

    BasicText(
        text = title.uppercase(),
        style = typography.xxs.semiBold.copy(colorPalette.accent),
        modifier = modifier
            .padding(start = 8.dp)
            .padding(horizontal = 8.dp)
    )
}

@Composable
fun SettingsGroupSpacer(
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier = modifier
            .height(24.dp)
    )
}
