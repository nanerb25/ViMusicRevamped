package com.nanerbs25.vimusicrevamped.ui.screens.settings

import android.text.format.Formatter
import androidx.annotation.OptIn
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.enums.CoilDiskCacheMaxSize
import com.nanerbs25.vimusicrevamped.enums.ExoPlayerDiskCacheMaxSize
import com.nanerbs25.vimusicrevamped.ui.components.themed.ConfirmationDialog
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.coilDiskCacheMaxSizeKey
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.exoPlayerDiskCacheMaxSizeKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.semiBold

@OptIn(ExperimentalCoilApi::class, UnstableApi::class)
@ExperimentalAnimationApi
@Composable
fun CacheSettings(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val (colorPalette) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current

    var coilDiskCacheMaxSize by rememberPreference(
        coilDiskCacheMaxSizeKey,
        CoilDiskCacheMaxSize.`128MB`
    )
    var exoPlayerDiskCacheMaxSize by rememberPreference(
        exoPlayerDiskCacheMaxSizeKey,
        ExoPlayerDiskCacheMaxSize.`2GB`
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

            SettingsDescription(text = "When the cache runs out of space, the resources that haven't been accessed for the longest time are cleared.")

            Coil.imageLoader(context).diskCache?.let { diskCache ->
                val diskCacheSize = remember(diskCache) {
                    diskCache.size
                }

                SettingsGroupSpacer()

                SettingsEntryGroupText(title = "Image cache")
                SettingsCardGroup {
                    EnumValueSelectorSettingsEntry(
                        title = "Max size",
                        selectedValue = coilDiskCacheMaxSize,
                        onValueSelected = { coilDiskCacheMaxSize = it }
                    )
                }
                SettingsDescription(
                    text = "${
                        Formatter.formatShortFileSize(
                            context,
                            diskCacheSize
                        )
                    } used (${diskCacheSize * 100 / coilDiskCacheMaxSize.bytes.coerceAtLeast(1)}%)"
                )
            }

            binder?.cache?.let { cache ->
                val (colorPalette, typography) = LocalAppearance.current

                val diskCacheSize by remember {
                    derivedStateOf {
                        cache.cacheSpace
                    }
                }

                val videoCacheSize by remember {
                    derivedStateOf {
                        cache.keys.filter { it.endsWith(":video") }.sumOf { key ->
                            cache.getCachedBytes(key, 0L, Long.MAX_VALUE)
                        }
                    }
                }

                val videoCacheCount by remember {
                    derivedStateOf {
                        cache.keys.count { it.endsWith(":video") }
                    }
                }

                var isShowingClearVideoCacheDialog by remember { mutableStateOf(false) }

                if (isShowingClearVideoCacheDialog) {
                    ConfirmationDialog(
                        text = "Are you sure you want to clear ${Formatter.formatShortFileSize(context, videoCacheSize)} of cached video streams? Audio cache will remain intact.",
                        confirmText = "Clear",
                        onDismiss = { isShowingClearVideoCacheDialog = false },
                        onConfirm = {
                            cache.keys.filter { it.endsWith(":video") }.forEach { key ->
                                runCatching { cache.removeResource(key) }
                            }
                        }
                    )
                }

                SettingsGroupSpacer()

                SettingsEntryGroupText(title = "Song cache")
                SettingsCardGroup {
                    EnumValueSelectorSettingsEntry(
                        title = "Max size",
                        selectedValue = exoPlayerDiskCacheMaxSize,
                        onValueSelected = { exoPlayerDiskCacheMaxSize = it }
                    )
                }
                SettingsDescription(
                    text = buildString {
                        append(Formatter.formatShortFileSize(context, diskCacheSize))
                        append(" used")
                        when (val size = exoPlayerDiskCacheMaxSize) {
                            ExoPlayerDiskCacheMaxSize.Unlimited -> {}
                            else -> append(" (${diskCacheSize * 100 / size.bytes}%)")
                        }
                    }
                )

                SettingsGroupSpacer()

                SettingsEntryGroupText(title = "Video cache")
                SettingsCardGroup {
                    SettingsEntry(
                        title = "Cached video size",
                        text = if (videoCacheSize > 0L) {
                            "${Formatter.formatShortFileSize(context, videoCacheSize)} used (${videoCacheCount} ${if (videoCacheCount == 1) "video" else "videos"})"
                        } else {
                            "0 B used (No cached videos)"
                        },
                        isEnabled = videoCacheSize > 0L,
                        onClick = { isShowingClearVideoCacheDialog = true },
                        trailingContent = {
                            if (videoCacheSize > 0L) {
                                Text(
                                    text = "Clear",
                                    style = typography.xs.semiBold.color(colorPalette.red)
                                )
                            }
                        }
                    )
                }
                SettingsDescription(
                    text = "Video cache stores streaming music video clips on disk to save network data when re-watching music videos."
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
        }

        SettingsTopAppBar(
            title = "Cache",
            onBack = onBack,
            topInset = topInset,
            scrollState = scrollState
        )
    }
}
