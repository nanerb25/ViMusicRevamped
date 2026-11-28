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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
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
import com.nanerbs25.vimusicrevamped.ui.components.themed.TabletPortraitBottomNavigationBarHeight
import com.nanerbs25.vimusicrevamped.ui.components.themed.BottomNavigationState
import com.nanerbs25.vimusicrevamped.ui.screens.albumRoute
import com.nanerbs25.vimusicrevamped.ui.screens.artistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.home.HomeScreen
import com.nanerbs25.vimusicrevamped.ui.screens.player.Player
import com.nanerbs25.vimusicrevamped.ui.screens.playlistRoute
import com.nanerbs25.vimusicrevamped.ui.styling.Appearance
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.colorPaletteOf
import com.nanerbs25.vimusicrevamped.ui.styling.dynamicColorPaletteOf
import com.nanerbs25.vimusicrevamped.ui.styling.typographyOf
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.colorPaletteModeKey
import com.nanerbs25.vimusicrevamped.utils.colorPaletteNameKey
import com.nanerbs25.vimusicrevamped.utils.forcePlay
import com.nanerbs25.vimusicrevamped.utils.getEnum
import com.nanerbs25.vimusicrevamped.utils.intent
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid12
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid6
import com.nanerbs25.vimusicrevamped.utils.isAtLeastAndroid8
import com.nanerbs25.vimusicrevamped.utils.preferences
import androidx.compose.ui.unit.Density
import com.nanerbs25.vimusicrevamped.enums.UiScale
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.uiScaleKey
import com.nanerbs25.vimusicrevamped.utils.thumbnailRoundnessKey
import com.nanerbs25.vimusicrevamped.utils.useSystemFontKey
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

        if (isAtLeastAndroid12) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.iconView?.animate()
                    ?.scaleX(1.15f)
                    ?.scaleY(1.15f)
                    ?.alpha(0f)
                    ?.setDuration(260L)
                    ?.setInterpolator(AccelerateDecelerateInterpolator())
                    ?.start()

                splashScreenView.animate()
                    .alpha(0f)
                    .setDuration(260L)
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
                        getEnum(thumbnailRoundnessKey, ThumbnailRoundness.Default)

                    val useSystemFont = getBoolean(useSystemFontKey, false)

                    val colorPalette =
                        colorPaletteOf(colorPaletteName, colorPaletteMode, isSystemInDarkTheme)

                    setSystemBarAppearance(colorPalette.isDark)

                    mutableStateOf(
                        Appearance(
                            colorPalette = colorPalette,
                            typography = typographyOf(colorPalette.text, useSystemFont),
                            thumbnailRoundness = thumbnailRoundness
                        )
                    )
                }
            }

            DisposableEffect(binder, isSystemInDarkTheme) {
                var bitmapListenerJob: Job? = null

                fun setDynamicPalette(colorPaletteMode: ColorPaletteMode) {
                    val isDark =
                        colorPaletteMode == ColorPaletteMode.Dark || (colorPaletteMode == ColorPaletteMode.System && isSystemInDarkTheme)

                    binder?.setBitmapListener { bitmap: Bitmap? ->
                        if (bitmap == null) {
                            val colorPalette =
                                colorPaletteOf(
                                    ColorPaletteName.Dynamic,
                                    colorPaletteMode,
                                    isSystemInDarkTheme
                                )

                            setSystemBarAppearance(colorPalette.isDark)

                            appearance = appearance.copy(
                                colorPalette = colorPalette,
                                typography = appearance.typography.copy(colorPalette.text)
                            )

                            return@setBitmapListener
                        }

                        bitmapListenerJob = coroutineScope.launch(Dispatchers.IO) {
                            dynamicColorPaletteOf(bitmap, isDark)?.let {
                                withContext(Dispatchers.Main) {
                                    setSystemBarAppearance(it.isDark)
                                }
                                appearance = appearance.copy(
                                    colorPalette = it,
                                    typography = appearance.typography.copy(it.text)
                                )
                            }
                        }
                    }
                }

                val listener =
                    SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
                        when (key) {
                            colorPaletteNameKey, colorPaletteModeKey -> {
                                val colorPaletteName =
                                    sharedPreferences.getEnum(
                                        colorPaletteNameKey,
                                        ColorPaletteName.Dynamic
                                    )

                                val colorPaletteMode =
                                    sharedPreferences.getEnum(
                                        colorPaletteModeKey,
                                        ColorPaletteMode.System
                                    )

                                if (colorPaletteName == ColorPaletteName.Dynamic) {
                                    setDynamicPalette(colorPaletteMode)
                                } else {
                                    bitmapListenerJob?.cancel()
                                    binder?.setBitmapListener(null)

                                    val colorPalette = colorPaletteOf(
                                        colorPaletteName,
                                        colorPaletteMode,
                                        isSystemInDarkTheme
                                    )

                                    setSystemBarAppearance(colorPalette.isDark)

                                    appearance = appearance.copy(
                                        colorPalette = colorPalette,
                                        typography = appearance.typography.copy(colorPalette.text),
                                    )
                                }
                            }

                            thumbnailRoundnessKey -> {
                                val thumbnailRoundness =
                                    sharedPreferences.getEnum(key, ThumbnailRoundness.Default)

                                appearance = appearance.copy(
                                    thumbnailRoundness = thumbnailRoundness
                                )
                            }

                            uiScaleKey, useSystemFontKey -> {
                                val useSystemFont = sharedPreferences.getBoolean(useSystemFontKey, false)

                                appearance = appearance.copy(
                                    typography = typographyOf(appearance.colorPalette.text, useSystemFont),
                                )
                            }
                        }
                    }

                with(preferences) {
                    registerOnSharedPreferenceChangeListener(listener)

                    val colorPaletteName = getEnum(colorPaletteNameKey, ColorPaletteName.Dynamic)
                    if (colorPaletteName == ColorPaletteName.Dynamic) {
                        setDynamicPalette(getEnum(colorPaletteModeKey, ColorPaletteMode.System))
                    }

                    onDispose {
                        bitmapListenerJob?.cancel()
                        binder?.setBitmapListener(null)
                        unregisterOnSharedPreferenceChangeListener(listener)
                    }
                }
            }

            val rippleTheme =
                remember(appearance.colorPalette.text, appearance.colorPalette.isDark) {
                    object : RippleTheme {
                        @Composable
                        override fun defaultColor(): Color = RippleTheme.defaultRippleColor(
                            contentColor = appearance.colorPalette.text,
                            lightTheme = !appearance.colorPalette.isDark
                        )

                        @Composable
                        override fun rippleAlpha(): RippleAlpha = RippleTheme.defaultRippleAlpha(
                            contentColor = appearance.colorPalette.text,
                            lightTheme = !appearance.colorPalette.isDark
                        )
                    }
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
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(appearance.colorPalette.background0)
                    ) {
                val density = LocalDensity.current
                val windowsInsets = WindowInsets.systemBars
                val bottomDp = with(density) { windowsInsets.getBottom(density).toDp() }
                val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
                val isTabletLandscape = isTablet && maxWidth > maxHeight
                val isTabletPortrait = isTablet && !isTabletLandscape
                val navigationRailWidth = if (isTabletLandscape) {
                    Dimensions.navigationRailWidthLandscape
                } else 0.dp
                val navigationBarHeight = if (isTabletPortrait) {
                    TabletPortraitBottomNavigationBarHeight
                } else BottomNavigationBarHeight
                val navigationBottomInset = if (isTabletLandscape) {
                    0.dp
                } else {
                    bottomDp + navigationBarHeight
                }
                val bottomNavigationHeight = if (isTabletLandscape) 0.dp else navigationBarHeight

                val playerBottomSheetState = rememberBottomSheetState(
                    dismissedBound = 0.dp,
                    collapsedBound = Dimensions.collapsedPlayer + bottomDp + bottomNavigationHeight,
                    expandedBound = maxHeight,
                )
                val queueBottomSheetState = rememberBottomSheetState(
                    dismissedBound = 0.dp,
                    collapsedBound = 72.dp,
                    expandedBound = maxHeight,
                    initialAnchor = collapsedAnchor
                )

                val playerAwareWindowInsets by remember(
                    bottomDp,
                    isTabletLandscape,
                    navigationBottomInset
                ) {
                    derivedStateOf {
                        val bottom = if (isTabletLandscape) {
                            playerBottomSheetState.value.coerceIn(
                                bottomDp,
                                playerBottomSheetState.collapsedBound
                            )
                        } else {
                            (playerBottomSheetState.value - navigationBottomInset)
                                .coerceIn(0.dp, Dimensions.collapsedPlayer)
                        }

                        windowsInsets
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                            .add(WindowInsets(bottom = bottom))
                    }
                }
                val menuState = remember { MenuState() }
                val menuVisibleFraction by animateFloatAsState(
                    targetValue = if (menuState.isDisplayed) 0f else 1f,
                    animationSpec = tween(durationMillis = 300)
                )

                CompositionLocalProvider(
                    LocalAppearance provides appearance,
                    LocalIndication provides rememberRipple(bounded = true),
                    LocalRippleTheme provides rippleTheme,
                    LocalShimmerTheme provides shimmerTheme,
                    LocalPlayerServiceBinder provides binder,
                    LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                    LocalMenuState provides menuState,
                    LocalLayoutDirection provides LayoutDirection.Ltr
                ) {
                    HomeScreen(
                        onPlaylistUrl = { url ->
                            onNewIntent(Intent.parseUri(url, 0))
                        },
                        bottomNavigationState = bottomNavigationState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = navigationRailWidth,
                                bottom = navigationBottomInset
                            )
                    )

                    val navigationVisibleFractionProvider = remember(playerBottomSheetState, menuState) {
                        {
                            val menuFraction = if (menuState.isDisplayed) 0f else menuVisibleFraction
                            ((1f - playerBottomSheetState.progress / 0.7f).coerceIn(0f, 1f) * menuFraction).coerceIn(0f, 1f)
                        }
                    }

                    Player(
                        layoutState = playerBottomSheetState,
                        queueLayoutState = queueBottomSheetState,
                        bottomNavigationHeight = bottomNavigationHeight,
                        navigationVisibleFractionProvider = navigationVisibleFractionProvider,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                    )

                    BottomSheetMenu(
                        state = menuState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                    )

                    AdaptiveNavigationBar(
                        isTabletLandscape = isTabletLandscape,
                        isTabletPortrait = isTabletPortrait,
                        selectedIndex = bottomNavigationState.selectedIndex,
                        onItemSelected = bottomNavigationState::select,
                        visibleFractionProvider = navigationVisibleFractionProvider,
                        modifier = if (isTabletLandscape) {
                            Modifier
                                .align(Alignment.TopStart)
                                .padding(
                                    bottom = maxOf(bottomDp, playerBottomSheetState.value)
                                )
                        } else {
                            Modifier.align(Alignment.BottomCenter)
                        }
                    )
                }

                DisposableEffect(binder?.player) {
                    val player = binder?.player ?: return@DisposableEffect onDispose { }

                    if (player.currentMediaItem == null) {
                        if (!playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.dismiss()
                        }
                    } else {
                        if (playerBottomSheetState.isDismissed) {
                            if (launchedFromNotification) {
                                intent.replaceExtras(Bundle())
                                playerBottomSheetState.expand(tween(700))
                            } else {
                                playerBottomSheetState.collapse(tween(700))
                            }
                        }
                    }

                    val listener = object : Player.Listener {
                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED && mediaItem != null) {
                                if (mediaItem.mediaMetadata.extras?.getBoolean("isFromPersistentQueue") != true) {
                                    playerBottomSheetState.expand(tween(500))
                                } else {
                                    playerBottomSheetState.collapse(tween(700))
                                }
                            }
                        }
                    }

                    player.addListener(listener)

                    onDispose { player.removeListener(listener) }
                }
            }
        }
    }
    }

        onNewIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        val uri = intent?.data ?: return

        intent.data = null
        this.intent = null

        Toast.makeText(this, "Opening url...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch(Dispatchers.IO) {
            when (val path = uri.pathSegments.firstOrNull()) {
                "playlist" -> uri.getQueryParameter("list")?.let { playlistId ->
                    val browseId = "VL$playlistId"

                    if (playlistId.startsWith("OLAK5uy_")) {
                        Innertube.playlistPage(BrowseBody(browseId = browseId))?.getOrNull()?.let {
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

        if (!isAtLeastAndroid8) {
            window.navigationBarColor =
                (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
    }
}

val LocalPlayerServiceBinder = staticCompositionLocalOf<PlayerService.Binder?> { null }

val LocalPlayerAwareWindowInsets = staticCompositionLocalOf<WindowInsets> { TODO() }
