package com.nanerbs25.vimusicrevamped.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.enums.BuiltInPlaylist
import com.nanerbs25.vimusicrevamped.models.SearchQuery
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.NetworkStatusBanner
import com.nanerbs25.vimusicrevamped.ui.components.themed.BottomNavigationState
import com.nanerbs25.vimusicrevamped.ui.screens.albumRoute
import com.nanerbs25.vimusicrevamped.ui.screens.artistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.builtInPlaylistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.discoverMoodsRoute
import com.nanerbs25.vimusicrevamped.ui.screens.discoverNewReleasesRoute
import com.nanerbs25.vimusicrevamped.ui.screens.globalRoutes
import com.nanerbs25.vimusicrevamped.ui.screens.localPlaylistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.moodRoute
import com.nanerbs25.vimusicrevamped.ui.screens.playlistRoute
import com.nanerbs25.vimusicrevamped.ui.screens.searchResultRoute
import com.nanerbs25.vimusicrevamped.ui.screens.searchresult.SearchResultScreen
import com.nanerbs25.vimusicrevamped.ui.screens.settingsRoute
import com.nanerbs25.vimusicrevamped.utils.homeScreenTabIndexKey
import com.nanerbs25.vimusicrevamped.utils.pauseSearchHistoryKey
import com.nanerbs25.vimusicrevamped.utils.preferences
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import it.vfsfitvnm.compose.persist.PersistMapCleanup
import it.vfsfitvnm.compose.routing.Route
import it.vfsfitvnm.compose.routing.RouteHandler
import it.vfsfitvnm.compose.routing.defaultStill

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
    @Suppress("UNUSED_PARAMETER") onPlaylistUrl: (String) -> Unit = {},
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
    var autoOpenDiscoverySearch by rememberSaveable { mutableStateOf(false) }
    var initialSearchQuery by rememberSaveable { mutableStateOf("") }
    val openDiscoverySearch: () -> Unit = {
        onTabChanged(1)
        autoOpenDiscoverySearch = true
    }

    PersistMapCleanup("home/")

    SideEffect {
        bottomNavigationState.selectedIndex = tabIndex
        bottomNavigationState.setSelectionHandler { selectedIndex ->
            currentRoute = null
            onTabChanged(selectedIndex)
            if (selectedIndex != 3) libraryPage = 0
            if (selectedIndex != 1) {
                autoOpenDiscoverySearch = false
                initialSearchQuery = ""
            }
        }
    }

    RouteHandler(
        route = currentRoute,
        onRouteChanged = { currentRoute = it },
        modifier = modifier,
        listenToGlobalEmitter = true,
        transitionSpec = { defaultStill }
    ) {
        globalRoutes()

        searchResultRoute { query ->
            SearchResultScreen(
                query = query,
                onSearchAgain = {
                    initialSearchQuery = query
                    onTabChanged(1)
                    autoOpenDiscoverySearch = true
                    pop()
                },
                onBack = pop
            )
        }

        host {
            val context = LocalContext.current
            BackHandler(enabled = tabIndex != 0) {
                if (tabIndex == 3 && libraryPage != 0) {
                    libraryPage = 0
                } else {
                    onTabChanged(0)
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
                AnimatedContent(
                    targetState = targetContent,
                    modifier = Modifier.weight(1f)
                ) { destination ->
                    saveableStateHolder.SaveableStateProvider(destination.key) {
                        when (destination.tabIndex) {
                            0 -> QuickPicks(
                                onAlbumClick = albumRoute::global,
                                onArtistClick = artistRoute::global,
                                onPlaylistClick = playlistRoute::global,
                                onFavoritesClick = { builtInPlaylistRoute(BuiltInPlaylist.Favorites) },
                                onSettingsClick = settingsRoute::global,
                                onSearchClick = openDiscoverySearch
                            )

                            1 -> HomeDiscovery(
                                onAlbumClick = albumRoute::global,
                                onPlaylistClick = playlistRoute::global,
                                onMoodClick = { mood ->
                                    mood.endpoint.browseId?.takeIf(String::isNotBlank)?.let { browseId ->
                                        moodRoute.global(browseId, mood.endpoint.params)
                                    }
                                },
                                onSearch = { searchQuery ->
                                    searchResultRoute.global(searchQuery)
                                    if (!context.preferences.getBoolean(pauseSearchHistoryKey, false)) {
                                        query {
                                            Database.insert(SearchQuery(query = searchQuery))
                                        }
                                    }
                                },
                                onDiscoverMoods = discoverMoodsRoute::global,
                                onDiscoverNewReleases = discoverNewReleasesRoute::global,
                                autoOpenSearch = autoOpenDiscoverySearch,
                                initialQuery = initialSearchQuery,
                                onSearchOpened = {
                                    autoOpenDiscoverySearch = false
                                }
                            )

                            2 -> if (destination.showingLocalMusic) {
                                HomeMp3(
                                    hasAudioPermission = canReadAudio,
                                    onSearchClick = openDiscoverySearch,
                                    onRequestAudioPermission = {
                                        audioPermissionLauncher.launch(audioPermission)
                                    },
                                    onSelectOnlineSongs = { isShowingLocalMusic = false }
                                )
                            } else {
                                HomeSongs(
                                    onSearchClick = openDiscoverySearch,
                                    onSelectLocalMusic = openLocalMusic
                                )
                            }

                            3 -> when (destination.libraryPage) {
                                1 -> HomeAlbums(
                                    onAlbumClick = { albumRoute.global(it.id) },
                                    onSearchClick = openDiscoverySearch,
                                    onBack = { libraryPage = 0 }
                                )
                                2 -> HomeArtistList(
                                    onArtistClick = { artistRoute.global(it.id) },
                                    onSearchClick = openDiscoverySearch,
                                    onBack = { libraryPage = 0 }
                                )
                                else -> HomePlaylists(
                                    onBuiltInPlaylist = builtInPlaylistRoute::global,
                                    onPlaylistClick = { localPlaylistRoute.global(it.id) },
                                    onAlbumsClick = { libraryPage = 1 },
                                    onArtistsClick = { libraryPage = 2 },
                                    onSearchClick = openDiscoverySearch
                                )
                            }
                        }
                    }
                }

                NetworkStatusBanner(
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
