package com.nanerbs25.vimusicrevamped.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.lerp
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.components.themed.Scaffold
import com.nanerbs25.vimusicrevamped.ui.components.themed.Switch
import com.nanerbs25.vimusicrevamped.ui.components.themed.ValueSelectorDialog
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.semiBold

private val GroupOuterRadius = 24.dp
private val GroupInnerRadius = 4.dp
private val GroupItemGap = 2.dp

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun SettingsScreen(onBack: () -> Unit = {}) {
    val saveableStateHolder = rememberSaveableStateHolder()
    var destination by rememberSaveable { mutableStateOf(SettingsDestination.Home) }

    if (destination != SettingsDestination.Home) {
        BackHandler {
            destination = SettingsDestination.Home
        }
    }

    Scaffold(
        topIconButtonId = null,
        onTopIconButtonClick = {},
        tabIndex = 0,
        onTabChanged = {},
        tabColumnContent = {},
        showTabs = false,
        content = { _ ->
            AnimatedContent(
                targetState = destination,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.98f, animationSpec = tween(200))) togetherWith
                            fadeOut(tween(150))
                }
            ) { page ->
                saveableStateHolder.SaveableStateProvider(page.name) {
                    when (page) {
                        SettingsDestination.Home -> SettingsHomePage(
                            onBack = onBack,
                            onNavigate = { destination = it }
                        )
                        SettingsDestination.Appearance -> AppearanceSettings(
                            onBack = { destination = SettingsDestination.Home }
                        )
                        SettingsDestination.Player -> PlayerSettings(
                            onBack = { destination = SettingsDestination.Home }
                        )
                        SettingsDestination.Cache -> CacheSettings(
                            onBack = { destination = SettingsDestination.Home }
                        )
                        SettingsDestination.Database -> DatabaseSettings(
                            onBack = { destination = SettingsDestination.Home }
                        )
                        SettingsDestination.Other -> OtherSettings(
                            onBack = { destination = SettingsDestination.Home }
                        )
                        SettingsDestination.About -> About(
                            onBack = { destination = SettingsDestination.Home }
                        )
                    }
                }
            }
        }
    )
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

private val CollapsedBarHeight = 64.dp
private val ExpandedExtraHeight = 68.dp

@Composable
internal fun SettingsTopAppBar(
    title: String,
    onBack: () -> Unit,
    topInset: Dp,
    scrollState: ScrollState? = null
) {
    val (colorPalette, typography) = LocalAppearance.current
    val density = LocalDensity.current

    val collapseRangePx = with(density) { ExpandedExtraHeight.toPx() }
    val scrollOffsetPx = scrollState?.value?.toFloat() ?: 0f
    val collapseFraction = if (collapseRangePx > 0f) {
        (scrollOffsetPx / collapseRangePx).coerceIn(0f, 1f)
    } else {
        0f
    }

    val barHeight = lerp(CollapsedBarHeight + ExpandedExtraHeight, CollapsedBarHeight, collapseFraction)
    val containerColor = lerp(colorPalette.background0, colorPalette.background1, collapseFraction * 0.65f)

    // Smoothly shrink and slide the title from the large expanded position into the top bar row
    val titleScale = androidx.compose.ui.util.lerp(1.42f, 1.0f, collapseFraction)
    val titleStartPadding = lerp(24.dp, 68.dp, collapseFraction)
    val titleBottomPadding = lerp(14.dp, 18.dp, collapseFraction)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor)
            .padding(top = topInset)
            .height(barHeight)
    ) {
        SettingsBackButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 12.dp)
        )

        Text(
            text = title,
            style = typography.l.semiBold.copy(color = colorPalette.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = titleStartPadding, end = 24.dp, bottom = titleBottomPadding)
                .graphicsLayer {
                    scaleX = titleScale
                    scaleY = titleScale
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
        )
    }
}

@Composable
internal fun SettingsBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette) = LocalAppearance.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colorPalette.background1,
        modifier = modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.chevron_back),
                contentDescription = "Back",
                tint = colorPalette.text,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Android 17 AOSP / M3 Expressive segmented card group.
 * Outer corners are clipped to 24.dp, inner items use 4.dp corners with a 2.dp gap.
 */
@Composable
fun SettingsCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(GroupItemGap),
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(GroupOuterRadius)),
        content = content
    )
}

@Composable
fun SettingsDivider() {
    // No-op: vertical gap between segmented cards is handled by SettingsCardGroup.
}

@Composable
private fun SettingsHomePage(
    onBack: () -> Unit,
    onNavigate: (SettingsDestination) -> Unit
) {
    val (colorPalette) = LocalAppearance.current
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
            Spacer(modifier = Modifier.height(topInset + CollapsedBarHeight + ExpandedExtraHeight))

            SettingsEntryGroupText(title = "General")
            SettingsCardGroup {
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
            }

            SettingsGroupSpacer()

            SettingsEntryGroupText(title = "Storage")
            SettingsCardGroup {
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
            }

            SettingsGroupSpacer()

            SettingsEntryGroupText(title = "About app")
            SettingsCardGroup {
                SettingsMenuCard(
                    title = "About",
                    summary = "Version, credits and links",
                    icon = R.drawable.information,
                    onClick = { onNavigate(SettingsDestination.About) }
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
        }

        SettingsTopAppBar(
            title = "Settings",
            onBack = onBack,
            topInset = topInset,
            scrollState = scrollState
        )
    }
}

@Composable
private fun SettingsMenuCard(
    title: String,
    summary: String,
    icon: Int,
    onClick: () -> Unit
) {
    val (colorPalette, typography) = LocalAppearance.current
    val itemShape = RoundedCornerShape(GroupInnerRadius)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(itemShape)
            .background(colorPalette.background1)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = colorPalette.accent.copy(alpha = if (colorPalette.isDark) 0.20f else 0.14f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = colorPalette.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = typography.s.semiBold.copy(color = colorPalette.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summary,
                style = typography.xs.copy(color = colorPalette.textSecondary),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Icon(
            painter = painterResource(R.drawable.chevron_forward),
            contentDescription = null,
            tint = colorPalette.textSecondary,
            modifier = Modifier.size(18.dp)
        )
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
        trailingContent = {
            Switch(
                isChecked = isChecked,
                onCheckedChange = onCheckedChange
            )
        },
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

    ListItem(
        headlineContent = {
            Text(
                text = title,
                style = typography.xs.semiBold.copy(color = colorPalette.text)
            )
        },
        supportingContent = {
            Text(
                text = text,
                style = typography.xxs.copy(color = colorPalette.textSecondary)
            )
        },
        trailingContent = trailingContent,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(GroupInnerRadius))
            .background(colorPalette.background1)
            .clickable(
                enabled = isEnabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .alpha(if (isEnabled) 1f else 0.48f)
    )
}

@Composable
fun SettingsDescription(
    text: String,
    modifier: Modifier = Modifier,
) {
    val (colorPalette, typography) = LocalAppearance.current
    Text(
        text = text,
        style = typography.xxs.copy(color = colorPalette.textSecondary),
        modifier = modifier.padding(horizontal = 24.dp, vertical = 10.dp)
    )
}

@Composable
fun ImportantSettingsDescription(
    text: String,
    modifier: Modifier = Modifier,
) {
    val (colorPalette, typography) = LocalAppearance.current
    Text(
        text = text,
        style = typography.xxs.copy(color = colorPalette.red),
        modifier = modifier.padding(horizontal = 24.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsEntryGroupText(
    title: String,
    modifier: Modifier = Modifier,
) {
    val (colorPalette, typography) = LocalAppearance.current
    Text(
        text = title,
        style = typography.xs.semiBold.copy(color = colorPalette.accent),
        modifier = modifier.padding(start = 28.dp, end = 24.dp, top = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsGroupSpacer(
    modifier: Modifier = Modifier,
) {
    Spacer(modifier = modifier.height(10.dp))
}