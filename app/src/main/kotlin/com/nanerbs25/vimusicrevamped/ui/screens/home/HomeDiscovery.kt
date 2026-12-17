package com.nanerbs25.vimusicrevamped.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.SearchQuery
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.ShimmerHost
import com.nanerbs25.vimusicrevamped.ui.components.themed.Header
import com.nanerbs25.vimusicrevamped.ui.components.themed.NonQueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.SecondaryTextButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextPlaceholder
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.components.themed.rememberMergedPadding
import com.nanerbs25.vimusicrevamped.ui.items.AlbumItem
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.accentContainer
import com.nanerbs25.vimusicrevamped.ui.styling.onAccentContainer
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.SnapLayoutInfoProvider
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.forcePlay
import com.nanerbs25.vimusicrevamped.utils.isLandscape
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.requests.discoverPage
import it.vfsfitvnm.innertube.requests.searchSuggestions
import kotlin.math.absoluteValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val MoodAccentSwatches = listOf(
    Color(0xFFE57373), Color(0xFFF06292), Color(0xFFBA68C8), Color(0xFF9575CD),
    Color(0xFF7986CB), Color(0xFF64B5F6), Color(0xFF4DD0E1), Color(0xFF4DB6AC),
    Color(0xFF81C784), Color(0xFFAED581), Color(0xFFFFD54F), Color(0xFFFFB74D)
)

@OptIn(ExperimentalAnimationApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeDiscovery(
    onAlbumClick: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onMoodClick: (Innertube.Mood.Item) -> Unit,
    onSearch: (String) -> Unit,
    onDiscoverMoods: () -> Unit,
    onDiscoverNewReleases: () -> Unit,
    autoOpenSearch: Boolean = false,
    initialQuery: String = "",
    onSearchOpened: () -> Unit = {}
) {
    val (colorPalette, typography) = LocalAppearance.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val menuState = LocalMenuState.current
    val binder = LocalPlayerServiceBinder.current

    var isSearching by rememberSaveable(autoOpenSearch) {
        mutableStateOf(autoOpenSearch || initialQuery.isNotEmpty())
    }
    var textFieldValue by rememberSaveable(initialQuery, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialQuery))
    }

    val focusRequester = remember { FocusRequester() }
    val searchIconPainter = painterResource(R.drawable.search)

    var discoverPage by persist<Result<Innertube.DiscoverPage>?>("home/discovery")

    LaunchedEffect(discoverPage) {
        if (discoverPage != null) return@LaunchedEffect
        discoverPage = withContext(Dispatchers.IO) {
            Innertube.discoverPage()
        }
    }

    LaunchedEffect(autoOpenSearch, initialQuery) {
        if (autoOpenSearch || initialQuery.isNotEmpty()) {
            isSearching = true
            onSearchOpened()
        }
    }

    BackHandler(enabled = isSearching) {
        isSearching = false
    }

    val history by Database.queries("%").collectAsState(initial = emptyList())
    var suggestionsResult by persist<Result<List<String>?>?>("search/online/suggestionsResult")

    LaunchedEffect(textFieldValue.text) {
        val trimmedQuery = textFieldValue.text.trim()
        if (trimmedQuery.isNotEmpty()) {
            delay(250)
            suggestionsResult = withContext(Dispatchers.IO) {
                Innertube.searchSuggestions(input = trimmedQuery)
            }
        } else {
            suggestionsResult = null
        }
    }

    var currentMediaId by remember(binder) {
        mutableStateOf(binder?.player?.currentMediaItem?.mediaId)
    }
    var shouldBePlaying by remember(binder) {
        mutableStateOf(binder?.player?.shouldBePlaying == true)
    }

    binder?.player?.DisposableListener {
        object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentMediaId = mediaItem?.mediaId
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
            }
        }
    }

    val scrollState = rememberScrollState()
    val moodGridState = rememberLazyGridState()
    val trendingGridState = rememberLazyGridState()

    val layoutDirection = LocalLayoutDirection.current
    val endInset = windowInsets
        .only(WindowInsetsSides.End)
        .asPaddingValues()
        .calculateEndPadding(layoutDirection)
    val bottomInset = windowInsets
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    val gridContentPadding = remember(endInset) {
        PaddingValues(
            start = Dimensions.screenHorizontalPadding,
            end = Dimensions.screenHorizontalPadding + endInset
        )
    }

    val sectionHeaderModifier = Modifier
        .fillMaxWidth()
        .padding(
            start = Dimensions.screenHorizontalPadding,
            end = Dimensions.screenHorizontalPadding + endInset,
            top = Dimensions.sectionTopSpacing,
            bottom = Dimensions.sectionBottomSpacing
        )

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = colorPalette.background0,
            topBar = {
                Header(
                    title = "Discover",
                    scrollBehavior = scrollBehavior
                )
            }
        ) { innerPadding ->
            val mergedPadding = rememberMergedPadding(innerPadding)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(mergedPadding)
            ) {
                val widthFactor = if (isLandscape && maxWidth * 0.475f >= 320.dp) 0.475f else 0.78f
                val moodSnapLayoutInfoProvider = remember(moodGridState, widthFactor) {
                    SnapLayoutInfoProvider(
                        lazyGridState = moodGridState,
                        positionInLayout = { layoutSize, itemSize ->
                            layoutSize * widthFactor / 2f - itemSize / 2f
                        }
                    )
                }
                val trendingSnapLayoutInfoProvider = remember(trendingGridState, widthFactor) {
                    SnapLayoutInfoProvider(
                        lazyGridState = trendingGridState,
                        positionInLayout = { layoutSize, itemSize ->
                            layoutSize * widthFactor / 2f - itemSize / 2f
                        }
                    )
                }
                val itemWidth = maxWidth * widthFactor
                val page = discoverPage?.getOrNull()

                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    M3SearchBar(
                        onClick = { isSearching = true },
                        modifier = Modifier.padding(
                            start = Dimensions.screenHorizontalPadding,
                            end = Dimensions.screenHorizontalPadding + endInset,
                            top = Dimensions.itemsVerticalPadding,
                            bottom = Dimensions.itemsVerticalPadding
                        )
                    )

                    page?.let { p ->
                        if (p.moods.isNotEmpty()) {
                            val sortedMoods = remember(p.moods) {
                                p.moods.sortedBy { it.title }
                            }

                            Row(
                                modifier = sectionHeaderModifier,
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BasicText(
                                    text = "Moods & Genres",
                                    style = typography.l.semiBold.color(colorPalette.text)
                                )

                                SecondaryTextButton(
                                    text = "More",
                                    onClick = onDiscoverMoods
                                )
                            }

                            LazyHorizontalGrid(
                                state = moodGridState,
                                rows = GridCells.Fixed(4),
                                flingBehavior = rememberSnapFlingBehavior(moodSnapLayoutInfoProvider),
                                contentPadding = gridContentPadding,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((4 * 68).dp)
                            ) {
                                itemsIndexed(
                                    items = sortedMoods,
                                    key = { index, mood ->
                                        "mood:$index:${mood.endpoint.params.orEmpty()}:${mood.title}"
                                    }
                                ) { _, mood ->
                                    MoodItem(
                                        mood = mood,
                                        width = itemWidth,
                                        onClick = { onMoodClick(mood) },
                                        modifier = Modifier.padding(4.dp)
                                    )
                                }
                            }
                        }

                        if (p.newReleaseAlbums.isNotEmpty()) {
                            Row(
                                modifier = sectionHeaderModifier,
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BasicText(
                                    text = "New Release Albums",
                                    style = typography.l.semiBold.color(colorPalette.text)
                                )

                                SecondaryTextButton(
                                    text = "More",
                                    onClick = onDiscoverNewReleases
                                )
                            }

                            LazyRow(
                                contentPadding = gridContentPadding,
                                horizontalArrangement = Arrangement.spacedBy(Dimensions.sectionContentSpacing)
                            ) {
                                itemsIndexed(
                                    items = p.newReleaseAlbums,
                                    key = { index, album -> "album:$index:${album.key}" }
                                ) { _, album ->
                                    AlbumItem(
                                        album = album,
                                        thumbnailSizeDp = Dimensions.thumbnails.album,
                                        thumbnailSizePx = Dimensions.thumbnails.album.px,
                                        alternative = true,
                                        modifier = Modifier.animatedClickable(onClick = {
                                            if (album.key.isNotBlank()) {
                                                onAlbumClick(album.key)
                                            }
                                        })
                                    )
                                }
                            }
                        }

                        if (p.trending.songs.isNotEmpty()) {
                            Row(
                                modifier = sectionHeaderModifier,
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BasicText(
                                    text = "Trending",
                                    style = typography.l.semiBold.color(colorPalette.text)
                                )

                                if (p.trending.endpoint?.browseId != null) {
                                    SecondaryTextButton(
                                        text = "More",
                                        onClick = { p.trending.endpoint?.browseId?.let(onPlaylistClick) }
                                    )
                                }
                            }

                            LazyHorizontalGrid(
                                state = trendingGridState,
                                rows = GridCells.Fixed(4),
                                flingBehavior = rememberSnapFlingBehavior(trendingSnapLayoutInfoProvider),
                                contentPadding = gridContentPadding,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((4 * 66).dp)
                            ) {
                                itemsIndexed(
                                    items = p.trending.songs,
                                    key = { index, song -> "trending:$index:${song.key}" }
                                ) { _, song ->
                                    val isCurrentSong = currentMediaId == song.key
                                    val rowBackground = if (isCurrentSong) {
                                        colorPalette.accentContainer.copy(
                                            alpha = if (shouldBePlaying) 0.55f else 0.35f
                                        )
                                    } else {
                                        Color.Transparent
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .width(itemWidth)
                                            .padding(end = 6.dp)
                                            .clip(RoundedCornerShape(Dimensions.cardCornerRadius))
                                            .background(rowBackground)
                                            .combinedClickable(
                                                onClick = {
                                                    // Play only the selected song and seed a single-track radio
                                                    // instead of using song.info?.endpoint (which points to the Trending playlist)
                                                    val mediaItem = song.asMediaItem
                                                    binder?.stopRadio()
                                                    binder?.player?.forcePlay(mediaItem)
                                                    binder?.setupRadio(
                                                        NavigationEndpoint.Endpoint.Watch(
                                                            videoId = mediaItem.mediaId
                                                        )
                                                    )
                                                },
                                                onLongClick = {
                                                    menuState.display {
                                                        NonQueuedMediaItemMenu(
                                                            onDismiss = menuState::hide,
                                                            mediaItem = song.asMediaItem
                                                        )
                                                    }
                                                }
                                            )
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            SongItem(
                                                song = song,
                                                thumbnailSizeDp = Dimensions.thumbnails.song,
                                                thumbnailSizePx = Dimensions.thumbnails.song.px
                                            )
                                        }

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .animatedClickable(
                                                    onClick = {
                                                        menuState.display {
                                                            NonQueuedMediaItemMenu(
                                                                onDismiss = menuState::hide,
                                                                mediaItem = song.asMediaItem
                                                            )
                                                        }
                                                    }
                                                )
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ellipsis_horizontal),
                                                contentDescription = "Track options",
                                                tint = colorPalette.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } ?: discoverPage?.exceptionOrNull()?.let {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = Dimensions.pageHorizontalPadding,
                                    vertical = Dimensions.sectionTopSpacing
                                )
                        ) {
                            BasicText(
                                text = "Couldn't load discovery content",
                                style = typography.s.secondary.center
                            )
                            Spacer(modifier = Modifier.height(Dimensions.sectionContentSpacing))
                            FilledTonalButton(
                                onClick = { discoverPage = null },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colorPalette.accentContainer,
                                    contentColor = colorPalette.onAccentContainer
                                )
                            ) {
                                BasicText(
                                    text = "Retry",
                                    style = typography.xs.semiBold.color(colorPalette.onAccentContainer)
                                )
                            }
                        }
                    } ?: ShimmerHost {
                        TextPlaceholder(modifier = sectionHeaderModifier)
                        LazyHorizontalGrid(
                            state = moodGridState,
                            rows = GridCells.Fixed(4),
                            flingBehavior = rememberSnapFlingBehavior(moodSnapLayoutInfoProvider),
                            contentPadding = gridContentPadding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((4 * 68).dp)
                        ) {
                            items(16) {
                                MoodItemPlaceholder(
                                    width = itemWidth,
                                    modifier = Modifier.padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search Overlay Dropdown hoisted as a sibling above Scaffold with zIndex
        AnimatedVisibility(
            visible = isSearching,
            enter = slideInVertically(
                initialOffsetY = { height -> height },
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(150, easing = FastOutSlowInEasing)),
            exit = slideOutVertically(
                targetOffsetY = { height -> height },
                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
                .padding(top = statusBarPadding.calculateTopPadding())
        ) {
            val quickMoodTags = remember(discoverPage) {
                discoverPage?.getOrNull()?.moods?.take(8)?.map { it.title }.orEmpty()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorPalette.background0)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = colorPalette.background1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = Dimensions.screenHorizontalPadding,
                                end = Dimensions.screenHorizontalPadding + endInset,
                                top = Dimensions.screenHorizontalPadding,
                                bottom = Dimensions.itemsVerticalPadding
                            )
                            .height(56.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 6.dp, end = 12.dp)
                        ) {
                            IconButton(
                                onClick = { isSearching = false },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.chevron_back),
                                    contentDescription = "Close search",
                                    tint = colorPalette.text,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            BasicTextField(
                                value = textFieldValue,
                                onValueChange = { textFieldValue = it },
                                textStyle = typography.s.semiBold.color(colorPalette.text),
                                singleLine = true,
                                maxLines = 1,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val q = textFieldValue.text.trim()
                                        if (q.isNotEmpty()) {
                                            isSearching = false
                                            onSearch(q)
                                        }
                                    }
                                ),
                                cursorBrush = SolidColor(colorPalette.accent),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (textFieldValue.text.isEmpty()) {
                                            BasicText(
                                                text = "Search songs, artists, albums...",
                                                style = typography.s.semiBold.color(colorPalette.textSecondary),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                            )

                            if (textFieldValue.text.isNotEmpty()) {
                                IconButton(
                                    onClick = { textFieldValue = TextFieldValue("") },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = "Clear",
                                        tint = colorPalette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    val overlayListPadding = PaddingValues(
                        end = endInset,
                        bottom = bottomInset + 32.dp
                    )

                    if (textFieldValue.text.isEmpty()) {
                        if (quickMoodTags.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(
                                        start = Dimensions.screenHorizontalPadding,
                                        end = Dimensions.screenHorizontalPadding + endInset,
                                        bottom = Dimensions.itemsVerticalPadding
                                    )
                            ) {
                                quickMoodTags.forEach { tag ->
                                    FilledTonalButton(
                                        onClick = {
                                            isSearching = false
                                            onSearch(tag)
                                        },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colorPalette.background2,
                                            contentColor = colorPalette.text
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        BasicText(
                                            text = tag,
                                            style = typography.xs.semiBold.color(colorPalette.text)
                                        )
                                    }
                                }
                            }
                        }

                        val searchHistoryListState = rememberLazyListState()
                        LazyColumn(
                            state = searchHistoryListState,
                            contentPadding = overlayListPadding,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (history.isNotEmpty()) {
                                item(key = "recent_header") {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 4.dp)
                                    ) {
                                        BasicText(
                                            text = "Recent searches",
                                            style = typography.xs.semiBold.color(colorPalette.textSecondary)
                                        )

                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .animatedClickable {
                                                    query { Database.clearQueries() }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            BasicText(
                                                text = "Clear",
                                                style = typography.xs.semiBold.color(colorPalette.accent)
                                            )
                                        }
                                    }
                                }

                                items(items = history, key = SearchQuery::id) { searchQuery ->
                                    val q = searchQuery.query
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animatedClickable {
                                                isSearching = false
                                                onSearch(q)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.time),
                                            contentDescription = null,
                                            tint = colorPalette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )

                                        Spacer(modifier = Modifier.width(16.dp))

                                        BasicText(
                                            text = searchQuery.query,
                                            style = typography.s.semiBold.color(colorPalette.text),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Spacer(modifier = Modifier.width(16.dp))

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .animatedClickable {
                                                    query { Database.delete(searchQuery) }
                                                }
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.close),
                                                contentDescription = "Delete",
                                                tint = colorPalette.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val suggestions = suggestionsResult?.getOrNull().orEmpty()
                        val searchSuggestionsListState = rememberLazyListState()
                        LazyColumn(
                            state = searchSuggestionsListState,
                            contentPadding = overlayListPadding,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(
                                items = suggestions,
                                key = { index, suggestion -> "suggestion:$index:$suggestion" }
                            ) { _, suggestion ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animatedClickable {
                                            isSearching = false
                                            onSearch(suggestion)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        painter = searchIconPainter,
                                        contentDescription = null,
                                        tint = colorPalette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )

                                    Spacer(modifier = Modifier.width(16.dp))

                                    BasicText(
                                        text = suggestion,
                                        style = typography.s.semiBold.color(colorPalette.text),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(isSearching) {
        if (isSearching) {
            delay(150)
            focusRequester.requestFocus()
        }
    }
}

@Composable
fun MoodItem(
    mood: Innertube.Mood.Item,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    onClick: (() -> Unit)? = null
) {
    val (colorPalette, typography) = LocalAppearance.current
    val cardShape = RoundedCornerShape(Dimensions.cardCornerRadius)
    val swatchColor = remember(mood.title, mood.stripeColor) {
        Color(mood.stripeColor)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .height(60.dp)
            .clip(cardShape)
            .background(colorPalette.background1)
            .then(if (onClick != null) Modifier.animatedClickable(onClick = onClick) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .fillMaxHeight()
                .background(swatchColor)
        )

        BasicText(
            text = mood.title,
            style = typography.s.semiBold.color(colorPalette.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp)
        )
    }
}

@Composable
fun MoodItemPlaceholder(
    width: Dp,
    modifier: Modifier = Modifier
) {
    val (colorPalette) = LocalAppearance.current
    Box(
        modifier = modifier
            .width(width)
            .height(60.dp)
            .clip(RoundedCornerShape(Dimensions.cardCornerRadius))
            .background(colorPalette.background2)
    )
}

@Composable
fun M3SearchBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colorPalette.background1,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .animatedClickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.search),
                contentDescription = "Search",
                tint = colorPalette.textSecondary,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            BasicText(
                text = "Search songs, artists, albums...",
                style = typography.s.semiBold.color(colorPalette.textSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}