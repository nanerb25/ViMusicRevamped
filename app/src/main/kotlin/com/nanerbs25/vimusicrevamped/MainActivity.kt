@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "TYPEALIAS_EXPANSION_DEPRECATION")
package com.nanerbs25.vimusicrevamped

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.Bundle
import android.os.IBinder
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.ripple.LocalRippleTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material.ripple.RippleTheme
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.Log
import androidx.media3.common.util.UnstableApi
import com.valentinilk.shimmer.LocalShimmerTheme
import com.valentinilk.shimmer.defaultShimmerTheme
import it.vfsfitvnm.compose.persist.PersistMap
import it.vfsfitvnm.compose.persist.PersistMapOwner
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.requests.playlistPage
import it.vfsfitvnm.innertube.requests.song
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteMode
import com.nanerbs25.vimusicrevamped.enums.ColorPaletteName
import com.nanerbs25.vimusicrevamped.enums.ThumbnailRoundness
import com.nanerbs25.vimusicrevamped.service.PlayerService
import com.nanerbs25.vimusicrevamped.ui.components.BottomSheetMenu
import com.nanerbs25.vimusicrevamped.ui.components.collapsedAnchor
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.MenuState
import com.nanerbs25.vimusicrevamped.ui.components.rememberBottomSheetState
import androidx.compose.animation.core.animateFloatAsState
import com.nanerbs25.vimusicrevamped.ui.components.themed.AdaptiveNavigationBar
import com.nanerbs25.vimusicrevamped.ui.components.themed.BottomNavigationBarHeight
import com.nanerbs25.vimusicrevamped.ui.components.themed.BottomNavigationState
import com.nanerbs25.vimusicrevamped.ui.screens.albumRoute
import com.nanerbs25.vimusicrevamped.ui.screens.artistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.home.HomeScreen
import com.nanerbs25.vimusicrevamped.ui.screens.player.CollapsedPlayer
import com.nanerbs25.vimusicrevamped.ui.screens.player.Player
import com.nanerbs25.vimusicrevamped.ui.screens.playlistRoute
import com.nanerbs25.vimusicrevamped.ui.styling.Appearance
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.colorPaletteOf
import com.nanerbs25.vimusicrevamped.ui.styling.PureBlackColorPalette
import com.nanerbs25.vimusicrevamped.ui.styling.dynamicColorPaletteOf
import com.nanerbs25.vimusicrevamped.ui.styling.extractArtworkColor
import com.nanerbs25.vimusicrevamped.ui.styling.typographyOf
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.colorPaletteModeKey
import com.nanerbs25.vimusicrevamped.utils.colorPaletteNameKey
import com.nanerbs25.vimusicrevamped.utils.forcePlay
import com.nanerbs25.vimusicrevamped.utils.getEnum
import com.nanerbs25.vimusicrevamped.utils.intent
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid12
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid6
import com.nanerbs25.vimusicrevamped.utils.preferences
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import androidx.compose.ui.unit.Density
import com.nanerbs25.vimusicrevamped.enums.UiScale
import com.nanerbs25.vimusicrevamped.utils.queueLoopEnabledKey
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.uiScaleKey
import com.nanerbs25.vimusicrevamped.utils.thumbnailRoundnessKey
import com.nanerbs25.vimusicrevamped.enums.AppFont
import com.nanerbs25.vimusicrevamped.utils.appFontKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity(), PersistMapOwner {
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service is PlayerService.Binder) {
                this@MainActivity.binder = service
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            binder = null
        }
    }

    private var binder by mutableStateOf<PlayerService.Binder?>(null)

    override lateinit var persistMap: PersistMap

    override fun onStart() {
        super.onStart()
        startService(Intent(this, PlayerService::class.java))
        bindService(intent<PlayerService>(), serviceConnection, Context.BIND_AUTO_CREATE)
    }

    @ExperimentalComposeUiApi
    @OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        @Suppress("DEPRECATION", "UNCHECKED_CAST")
        persistMap = lastCustomNonConfigurationInstance as? PersistMap ?: PersistMap()

        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
        }

        if (isAtLeastAndroid12) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.iconView?.animate()
                    ?.scaleX(1.20f)
                    ?.scaleY(1.20f)
                    ?.alpha(0f)
                    ?.setDuration(320L)
                    ?.setInterpolator(AccelerateDecelerateInterpolator())
                    ?.start()

                splashScreenView.animate()
                    .alpha(0f)
                    .setDuration(320L)
                    .setInterpolator(AccelerateDecelerateInterpolator())
                    .withEndAction {
                        splashScreenView.remove()
                    }
                    .start()
            }
        }

        val launchedFromNotification = intent?.extras?.getBoolean("expandPlayerBottomSheet") == true

        setContent {
            val coroutineScope = rememberCoroutineScope()
            val bottomNavigationState = remember { BottomNavigationState() }
            val isSystemInDarkTheme = isSystemInDarkTheme()

            var appearance by rememberSaveable(
                isSystemInDarkTheme,
                stateSaver = Appearance.Companion
            ) {
                with(preferences) {
                    val colorPaletteName = getEnum(colorPaletteNameKey, ColorPaletteName.Dynamic)
                    val colorPaletteMode = getEnum(colorPaletteModeKey, ColorPaletteMode.System)
                    val thumbnailRoundness =
                        getEnum(thumbnailRoundnessKey, ThumbnailRoundness.Heavy)

                    val appFont =
                        getEnum(appFontKey, AppFont.Montserrat)

                    val colorPalette =
                        colorPaletteOf(colorPaletteName, colorPaletteMode, isSystemInDarkTheme)

                    setSystemBarAppearance(colorPalette.isDark)

                    mutableStateOf(
                        Appearance(
                            colorPalette = colorPalette,
                            typography = typographyOf(colorPalette.text, appFont),
                            thumbnailRoundness = thumbnailRoundness
                        )
                    )
                }
            }

            DisposableEffect(binder, isSystemInDarkTheme) {
                var bitmapListenerJob: Job? = null
                var currentBitmap: Bitmap? = null

                fun updatePaletteWithBitmap(bitmap: Bitmap?, force: Boolean = false) {
                    if (!force && bitmap != null && bitmap === currentBitmap) return
                    currentBitmap = bitmap

                    val colorPaletteName = preferences.getEnum(colorPaletteNameKey, ColorPaletteName.Dynamic)
                    val colorPaletteMode = preferences.getEnum(colorPaletteModeKey, ColorPaletteMode.System)
                    val isDark = colorPaletteMode == ColorPaletteMode.Dark ||
                            (colorPaletteMode == ColorPaletteMode.System && isSystemInDarkTheme)

                    bitmapListenerJob?.cancel()

                    // Keep the previous palette while a new track's artwork is still loading
                    if (bitmap == null) {
                        if (force) {
                            val basePalette = colorPaletteOf(colorPaletteName, colorPaletteMode, isSystemInDarkTheme)
                            setSystemBarAppearance(basePalette.isDark)
                            appearance = appearance.copy(
                                colorPalette = basePalette,
                                typography = appearance.typography.copy(basePalette.text)
                            )
                        }
                        return
                    }

                    bitmapListenerJob = coroutineScope.launch(Dispatchers.Default) {
                        val updatedPalette = if (colorPaletteName == ColorPaletteName.Dynamic) {
                            dynamicColorPaletteOf(bitmap, isDark)
                        } else {
                            val basePalette = colorPaletteOf(colorPaletteName, colorPaletteMode, isSystemInDarkTheme)
                            val artworkTint = if (basePalette === PureBlackColorPalette) {
                                null
                            } else {
                                extractArtworkColor(bitmap, isDark, basePalette.background2)
                            }
                            basePalette.copy(artworkColor = artworkTint)
                        } ?: return@launch

                        withContext(Dispatchers.Main) {
                            setSystemBarAppearance(updatedPalette.isDark)
                            appearance = appearance.copy(
                                colorPalette = updatedPalette,
                                typography = appearance.typography.copy(updatedPalette.text)
                            )
                        }
                    }
                }

                binder?.setBitmapListener { bitmap ->
                    updatePaletteWithBitmap(bitmap)
                }

                val listener =
                    SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
                        when (key) {
                            colorPaletteNameKey, colorPaletteModeKey -> {
                                updatePaletteWithBitmap(currentBitmap, force = true)
                            }

                            thumbnailRoundnessKey -> {
                                val thumbnailRoundness =
                                    sharedPreferences.getEnum(key, ThumbnailRoundness.Heavy)

                                appearance = appearance.copy(
                                    thumbnailRoundness = thumbnailRoundness
                                )
                            }

                            uiScaleKey, appFontKey -> {
                                val appFont = sharedPreferences.getEnum(key, AppFont.Montserrat)

                                appearance = appearance.copy(
                                    typography = typographyOf(appearance.colorPalette.text, appFont),
                                )
                            }
                        }
                    }

                with(preferences) {
                    registerOnSharedPreferenceChangeListener(listener)

                    onDispose {
                        bitmapListenerJob?.cancel()
                        binder?.setBitmapListener(null)
                        unregisterOnSharedPreferenceChangeListener(listener)
                    }
                }
            }

            val rippleConfiguration =
                remember(appearance.colorPalette.text) {
                    androidx.compose.material3.RippleConfiguration(color = appearance.colorPalette.text)
                }

            val shimmerTheme = remember {
                defaultShimmerTheme.copy(
                    animationSpec = infiniteRepeatable(
                        animation = tween(
                            durationMillis = 800,
                            easing = LinearEasing,
                            delayMillis = 250,
                        ),
                        repeatMode = RepeatMode.Restart
                    ),
                    shaderColors = listOf(
                        Color.Unspecified.copy(alpha = 0.25f),
                        Color.White.copy(alpha = 0.50f),
                        Color.Unspecified.copy(alpha = 0.25f),
                    ),
                )
            }

            val uiScale by rememberPreference(uiScaleKey, UiScale.Default)
            val currentDensity = LocalDensity.current
            val scaledDensity = remember(currentDensity, uiScale) {
                Density(
                    density = currentDensity.density * uiScale.factor,
                    fontScale = currentDensity.fontScale * uiScale.factor
                )
            }

            val m3ColorScheme = remember(appearance.colorPalette) {
                val isDark = appearance.colorPalette.isDark
                if (isDark) {
                    androidx.compose.material3.darkColorScheme(
                        primary = appearance.colorPalette.accent,
                        onPrimary = appearance.colorPalette.onAccent,
                        background = appearance.colorPalette.background0,
                        onBackground = appearance.colorPalette.text,
                        surface = appearance.colorPalette.background1,
                        onSurface = appearance.colorPalette.text,
                        surfaceVariant = appearance.colorPalette.background2,
                        onSurfaceVariant = appearance.colorPalette.textSecondary
                    )
                } else {
                    androidx.compose.material3.lightColorScheme(
                        primary = appearance.colorPalette.accent,
                        onPrimary = appearance.colorPalette.onAccent,
                        background = appearance.colorPalette.background0,
                        onBackground = appearance.colorPalette.text,
                        surface = appearance.colorPalette.background1,
                        onSurface = appearance.colorPalette.text,
                        surfaceVariant = appearance.colorPalette.background2,
                        onSurfaceVariant = appearance.colorPalette.textSecondary
                    )
                }
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                androidx.compose.material3.MaterialTheme(colorScheme = m3ColorScheme) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(appearance.colorPalette.background0)
                    ) {
                val density = LocalDensity.current
                val windowsInsets = WindowInsets.systemBars
                val bottomDp = with(density) { windowsInsets.getBottom(density).toDp() }
                val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
                val navigationBarHeight = BottomNavigationBarHeight

                var isPlayerExpanded by rememberSaveable { mutableStateOf(launchedFromNotification) }

                val player = binder?.player
                val currentMediaItem = player?.currentMediaItem
                val shouldBePlaying = player?.shouldBePlaying == true
                val currentPlaybackState = player?.playbackState ?: Player.STATE_IDLE

                val miniPlayerHeight = if (currentMediaItem != null) Dimensions.collapsedPlayer + 8.dp else 0.dp
                val totalBottomInset = bottomDp + navigationBarHeight + miniPlayerHeight

                val playerAwareWindowInsets by remember(
                    bottomDp,
                    currentMediaItem
                ) {
                    derivedStateOf {
                        windowsInsets
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                            .add(WindowInsets(bottom = totalBottomInset))
                    }
                }
                val menuState = remember { MenuState() }

                CompositionLocalProvider(
                    LocalAppearance provides appearance,
                    LocalIndication provides androidx.compose.material3.ripple(bounded = true),
                    androidx.compose.material3.LocalRippleConfiguration provides rippleConfiguration,
                    LocalShimmerTheme provides shimmerTheme,
                    LocalPlayerServiceBinder provides binder,
                    LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                    LocalMenuState provides menuState,
                    LocalLayoutDirection provides LayoutDirection.Ltr
                ) {
                    // 1. Underlying Main Application Content (HomeScreen)
                    HomeScreen(
                        onPlaylistUrl = { url ->
                            onNewIntent(Intent.parseUri(url, 0))
                        },
                        bottomNavigationState = bottomNavigationState,
                        modifier = Modifier.fillMaxSize()
                    )

                    // 2. Bottom Navigation Bar - Stationary background layer
                    AdaptiveNavigationBar(
                        isTablet = isTablet,
                        selectedIndex = bottomNavigationState.selectedIndex,
                        onItemSelected = bottomNavigationState::select,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    val currentBinder = binder
                    // 3. Standalone Mini-Player Overlay
                    if (currentMediaItem != null && currentBinder != null) {
                        CollapsedPlayer(
                            binder = currentBinder,
                            mediaItem = currentMediaItem,
                            shouldBePlaying = shouldBePlaying,
                            currentPlaybackState = currentPlaybackState,
                            onExpand = { isPlayerExpanded = true },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // 4. Standalone Full-Screen Expanded Player Overlay with Dark Scrim
                    if (currentBinder != null) {
                        Player(
                            isExpanded = isPlayerExpanded,
                            onCollapse = { isPlayerExpanded = false },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // 5. Context Menu Sheet
                    BottomSheetMenu(
                        state = menuState,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                DisposableEffect(binder?.player) {
                    val p = binder?.player ?: return@DisposableEffect onDispose { }

                    if (p.currentMediaItem == null) {
                        isPlayerExpanded = false
                    } else if (launchedFromNotification) {
                        intent.replaceExtras(Bundle())
                        isPlayerExpanded = true
                    }

                    val listener = object : Player.Listener {
                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            if (mediaItem != null) {
                                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
                                    val isPersistent = mediaItem.mediaMetadata.extras?.getBoolean("isFromPersistentQueue") == true
                                    if (!isPersistent) {
                                        isPlayerExpanded = true
                                    }
                                }
                            }
                        }
                    }

                    p.addListener(listener)

                    onDispose { p.removeListener(listener) }
                }
            }
        }
    }
    }

        intent?.let { onNewIntent(it) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        val uri = intent.data ?: return

        intent.data = null
        this.intent = null

        Toast.makeText(this, "Opening url...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch(Dispatchers.IO) {
            when (val path = uri.pathSegments.firstOrNull()) {
                 "playlist" -> uri.getQueryParameter("list")?.let { playlistId ->
                    val browseId = "VL$playlistId"

                    if (playlistId.startsWith("OLAK5uy_")) {
                        Innertube.playlistPage(browseId = browseId)?.getOrNull()?.let {
                            it.songsPage?.items?.firstOrNull()?.album?.endpoint?.browseId?.let { browseId ->
                                albumRoute.ensureGlobal(browseId)
                            }
                        }
                    } else {
                        playlistRoute.ensureGlobal(browseId)
                    }
                }

                "channel", "c" -> uri.lastPathSegment?.let { channelId ->
                    artistRoute.ensureGlobal(channelId)
                }

                else -> when {
                    path == "watch" -> uri.getQueryParameter("v")
                    uri.host == "youtu.be" -> path
                    else -> null
                }?.let { videoId ->
                    Innertube.song(videoId)?.getOrNull()?.let { song ->
                        val binder = snapshotFlow { binder }.filterNotNull().first()
                        withContext(Dispatchers.Main) {
                            binder.player.forcePlay(song.asMediaItem)
                        }
                    }
                }
            }
        }
    }

    override fun onRetainCustomNonConfigurationInstance() = persistMap

    override fun onStop() {
        unbindService(serviceConnection)
        super.onStop()
    }

    override fun onDestroy() {
        if (!isChangingConfigurations) {
            persistMap.clear()
        }

        super.onDestroy()
    }

    private fun setSystemBarAppearance(isDark: Boolean) {
        with(WindowCompat.getInsetsController(window, window.decorView.rootView)) {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }

        if (!isAtLeastAndroid6) {
            window.statusBarColor =
                (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }

        // Draw Compose content/gradient underneath the system navigation area on every
        // supported Android version. Android 10+ may otherwise add an opaque contrast scrim.
        window.navigationBarColor = Color.Transparent.toArgb()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }
}

val LocalPlayerServiceBinder = staticCompositionLocalOf<PlayerService.Binder?> { null }

val LocalPlayerAwareWindowInsets = staticCompositionLocalOf<WindowInsets> { TODO() }
