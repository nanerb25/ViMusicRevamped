package com.nanerbs25.vimusicrevamped.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.with
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import it.vfsfitvnm.compose.persist.PersistMapCleanup
import it.vfsfitvnm.compose.routing.RouteHandler
import it.vfsfitvnm.compose.routing.Route
import it.vfsfitvnm.compose.routing.defaultStacking
import it.vfsfitvnm.compose.routing.defaultStill
import it.vfsfitvnm.compose.routing.defaultUnstacking
import it.vfsfitvnm.compose.routing.isStacking
import it.vfsfitvnm.compose.routing.isUnknown
import it.vfsfitvnm.compose.routing.isUnstacking
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.components.NetworkStatusBanner
import androidx.compose.foundation.layout.Column
import com.nanerbs25.vimusicrevamped.models.SearchQuery
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.themed.BottomNavigationState
import com.nanerbs25.vimusicrevamped.ui.screens.albumRoute
import com.nanerbs25.vimusicrevamped.ui.screens.artistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.builtInPlaylistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.builtinplaylist.BuiltInPlaylistScreen
import com.nanerbs25.vimusicrevamped.ui.screens.globalRoutes
import com.nanerbs25.vimusicrevamped.ui.screens.localPlaylistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.localplaylist.LocalPlaylistScreen
import com.nanerbs25.vimusicrevamped.ui.screens.playlistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.search.SearchScreen
import com.nanerbs25.vimusicrevamped.ui.screens.searchResultRoute
import com.nanerbs25.vimusicrevamped.ui.screens.searchRoute
import com.nanerbs25.vimusicrevamped.ui.screens.searchresult.SearchResultScreen
import com.nanerbs25.vimusicrevamped.ui.screens.settings.SettingsScreen
import com.nanerbs25.vimusicrevamped.ui.screens.settingsRoute
import com.nanerbs25.vimusicrevamped.utils.homeScreenTabIndexKey
import com.nanerbs25.vimusicrevamped.utils.pauseSearchHistoryKey
import com.nanerbs25.vimusicrevamped.utils.preferences
import com.nanerbs25.vimusicrevamped.utils.rememberPreference

private data class HomeContentDestination(
    val tabIndex: Int,
    val libraryPage: Int,
    val showingLocalMusic: Boolean
) {
    val key: String
        get() = "$tabIndex:$libraryPage:$showingLocalMusic"
}

@ExperimentalFoundationApi
@ExperimentalAnimationApi
@Composable
fun HomeScreen(
    onPlaylistUrl: (String) -> Unit,
    bottomNavigationState: BottomNavigationState,
    modifier: Modifier = Modifier
) {
    val saveableStateHolder = rememberSaveableStateHolder()
    var currentRoute by rememberSaveable(stateSaver = Route.Saver) {
        mutableStateOf<Route?>(null)
    }
    val (tabIndex, onTabChanged) = rememberPreference(
        homeScreenTabIndexKey,
        defaultValue = 0
    )
    var libraryPage by rememberSaveable { mutableStateOf(0) }
    var isShowingLocalMusic by rememberSaveable { mutableStateOf(false) }

    PersistMapCleanup("home/")

    SideEffect {
        bottomNavigationState.selectedIndex = if (currentRoute == settingsRoute) 3 else tabIndex
        bottomNavigationState.setSelectionHandler { selectedIndex ->
            when (selectedIndex) {
                in 0..2 -> {
                    currentRoute = null
                    onTabChanged(selectedIndex)
                    if (selectedIndex != 2) libraryPage = 0
                }
                3 -> currentRoute = settingsRoute
            }
        }
    }

    RouteHandler(
        route = currentRoute,
        onRouteChanged = { currentRoute = it },
        modifier = modifier,
        listenToGlobalEmitter = true,
        transitionSpec = {
            when {
                isStacking -> defaultStacking
                isUnstacking -> defaultUnstacking
                isUnknown -> when {
                    initialState.route == searchRoute && targetState.route == searchResultRoute -> defaultStacking
                    initialState.route == searchResultRoute && targetState.route == searchRoute -> defaultUnstacking
                    else -> defaultStill
                }

                else -> defaultStill
            }
        }
    ) {
        globalRoutes()

        settingsRoute {
            SettingsScreen()
        }

        localPlaylistRoute { playlistId ->
            LocalPlaylistScreen(
                playlistId = playlistId ?: error("playlistId cannot be null")
            )
        }

        builtInPlaylistRoute { builtInPlaylist ->
            BuiltInPlaylistScreen(
                builtInPlaylist = builtInPlaylist
            )
        }

        searchResultRoute { query ->
            SearchResultScreen(
                query = query,
                onSearchAgain = {
                    searchRoute(query)
                }
            )
        }

        searchRoute { initialTextInput ->
            val context = LocalContext.current
            SearchScreen(
                initialTextInput = initialTextInput,
                onSearch = { query ->
                    pop()
                    searchResultRoute(query)

                    if (!context.preferences.getBoolean(pauseSearchHistoryKey, false)) {
                        query {
                            Database.insert(SearchQuery(query = query))
                        }
                    }
                },
                onViewPlaylist = onPlaylistUrl
            )
        }

        host {
            val context = LocalContext.current
            BackHandler(enabled = tabIndex == 2 && libraryPage != 0) { libraryPage = 0 }
            LaunchedEffect(Unit) {
                val prefs = context.preferences
                if (!prefs.getBoolean("homeLibraryTabMigrated", false)) {
                    val oldIndex = prefs.getInt(homeScreenTabIndexKey, 0)
                    val migrated = when (oldIndex) {
                        3, 5 -> 1
                        4 -> 2
                        else -> oldIndex.coerceIn(0, 2)
                    }
                    if (oldIndex == 3 || oldIndex == 5) isShowingLocalMusic = true
                    prefs.edit().putInt(homeScreenTabIndexKey, migrated)
                        .putBoolean("homeLibraryTabMigrated", true).apply()
                    onTabChanged(migrated)
                } else {
                    val savedIndex = prefs.getInt(homeScreenTabIndexKey, 0)
                    if (savedIndex == 3) {
                        isShowingLocalMusic = true
                        onTabChanged(1)
                    } else if (savedIndex > 3) {
                        onTabChanged(2)
                    }
                }
            }
            val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            var canReadAudio by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(context, audioPermission) ==
                        PackageManager.PERMISSION_GRANTED
                )
            }
            val audioPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted -> canReadAudio = granted }
            val openLocalMusic = {
                isShowingLocalMusic = true
                canReadAudio = ContextCompat.checkSelfPermission(
                    context,
                    audioPermission
                ) == PackageManager.PERMISSION_GRANTED
                if (!canReadAudio) audioPermissionLauncher.launch(audioPermission)
            }

            val targetContent = HomeContentDestination(
                tabIndex = tabIndex,
                libraryPage = libraryPage,
                showingLocalMusic = isShowingLocalMusic
            )

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                NetworkStatusBanner()

                AnimatedContent(
                    targetState = targetContent,
                    transitionSpec = { fadeIn(tween(190)) with fadeOut(tween(150)) },
                    modifier = Modifier.weight(1f)
                ) { destination ->
                saveableStateHolder.SaveableStateProvider(destination.key) {
                    when (destination.tabIndex) {
                        0 -> QuickPicks(
                            onAlbumClick = { albumRoute(it) },
                            onArtistClick = { artistRoute(it) },
                            onPlaylistClick = { playlistRoute(it) },
                            onSearchClick = { searchRoute("") }
                        )

                        1 -> if (destination.showingLocalMusic) {
                            HomeMp3(
                                hasAudioPermission = canReadAudio,
                                onRequestAudioPermission = {
                                    audioPermissionLauncher.launch(audioPermission)
                                },
                                onSearchClick = { searchRoute("") },
                                onSelectOnlineSongs = { isShowingLocalMusic = false }
                            )
                        } else {
                            HomeSongs(
                                onSearchClick = { searchRoute("") },
                                onSelectLocalMusic = openLocalMusic
                            )
                        }

                        2 -> when (destination.libraryPage) {
                            1 -> HomeAlbums(
                                onAlbumClick = { albumRoute(it.id) },
                                onSearchClick = { searchRoute("") },
                                onBack = { libraryPage = 0 }
                            )
                            2 -> HomeArtistList(
                                onArtistClick = { artistRoute(it.id) },
                                onSearchClick = { searchRoute("") },
                                onBack = { libraryPage = 0 }
                            )
                            else -> HomePlaylists(
                                onBuiltInPlaylist = { builtInPlaylistRoute(it) },
                                onPlaylistClick = { localPlaylistRoute(it.id) },
                                onAlbumsClick = { libraryPage = 1 },
                                onArtistsClick = { libraryPage = 2 },
                                onSearchClick = { searchRoute("") }
                            )
                        }
                    }
                }
            }
        }
    }
}
}
