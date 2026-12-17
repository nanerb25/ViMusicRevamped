@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "TYPEALIAS_EXPANSION_DEPRECATION")

package com.nanerbs25.vimusicrevamped.ui.screens.localplaylist

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.PlaylistWithSongs
import com.nanerbs25.vimusicrevamped.models.Song
import com.nanerbs25.vimusicrevamped.query
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.MusicBars
import com.nanerbs25.vimusicrevamped.ui.components.themed.ConfirmationDialog
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderIconButton
import com.nanerbs25.vimusicrevamped.ui.components.themed.InPlaylistMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextFieldDialog
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable
import com.nanerbs25.vimusicrevamped.ui.items.SongItem
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.onOverlay
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.DisposableListener
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.enqueue
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.forcePlayFromBeginning
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.shouldBePlaying
import com.nanerbs25.vimusicrevamped.utils.toast
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.compose.reordering.ReorderingLazyColumn
import it.vfsfitvnm.compose.reordering.animateItemPlacement
import it.vfsfitvnm.compose.reordering.draggedItem
import it.vfsfitvnm.compose.reordering.rememberReorderingState
import it.vfsfitvnm.compose.reordering.reorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.withContext

private data class IndexedPlaylistSong(
    val originalIndex: Int,
    val song: Song
)

@OptIn(ExperimentalMaterial3Api::class)
@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Composable
fun LocalPlaylistSongs(
    playlistId: Long,
    onDelete: () -> Unit,
    onBack: () -> Unit = {},
) {
    val (colorPalette, typography) = LocalAppearance.current
    val thumbnailShape = LocalAppearance.current.thumbnailShape
    val context = LocalContext.current
    val density = LocalDensity.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current

    var playlistWithSongs by persist<PlaylistWithSongs?>("localPlaylist/$playlistId/playlistWithSongs")

    LaunchedEffect(playlistId) {
        Database.playlistWithSongs(playlistId).filterNotNull().collect { playlistWithSongs = it }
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

    val songs = playlistWithSongs?.songs ?: emptyList()
    val playlistName = playlistWithSongs?.playlist?.name ?: "Local playlist"
    val artworkUrls = remember(songs) {
        songs.mapNotNull { it.thumbnailUrl?.takeIf(String::isNotBlank) }.distinct().take(4)
    }
    val primaryArtworkUrl = artworkUrls.firstOrNull()

    // Extract atmospheric header color from the playlist artwork
    var extractedColor by remember { mutableStateOf<Color?>(null) }
    LaunchedEffect(primaryArtworkUrl) {
        if (primaryArtworkUrl == null) {
            extractedColor = null
            return@LaunchedEffect
        }
        extractedColor = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(primaryArtworkUrl)
                    .size(128)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                val bitmap: Bitmap? = (result as? SuccessResult)?.drawable?.toBitmap()
                bitmap?.let { bmp ->
                    val palette = Palette.from(bmp).generate()
                    val rgb = palette.getVibrantColor(
                        palette.getDominantColor(
                            palette.getMutedColor(0)
                        )
                    )
                    if (rgb != 0) Color(rgb) else null
                }
            }.getOrNull()
        }
    }

    val atmosphericColor by animateColorAsState(
        targetValue = extractedColor ?: colorPalette.accent,
        animationSpec = tween(durationMillis = 450),
        label = "playlistAtmosphericColor"
    )

    var isSearchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredSongs by remember(songs, searchQuery) {
        derivedStateOf {
            val trimmed = searchQuery.trim()
            if (trimmed.isEmpty()) {
                songs.mapIndexed { idx, song -> IndexedPlaylistSong(idx, song) }
            } else {
                songs.mapIndexedNotNull { idx, song ->
                    val matchesTitle = song.title.contains(trimmed, ignoreCase = true)
                    val matchesArtist = song.artistsText?.contains(trimmed, ignoreCase = true) == true
                    if (matchesTitle || matchesArtist) IndexedPlaylistSong(idx, song) else null
                }
            }
        }
    }

    val lazyListState = rememberLazyListState()

    val reorderingState = rememberReorderingState(
        lazyListState = lazyListState,
        key = songs,
        onDragEnd = { fromIndex, toIndex ->
            if (searchQuery.isBlank()) {
                query {
                    Database.move(playlistId, fromIndex, toIndex)
                }
            }
        },
        extraItemCount = 1
    )

    val musicBarsTransition = updateTransition(
        targetState = if (reorderingState.isDragging) null else currentMediaId,
        label = "localPlaylistPlayingBars"
    )

    // Smoothly collapse & pin top bar as the user scrolls past the hero artwork/title
    val collapseRangePx = with(density) { 210.dp.toPx() }
    val topBarCollapseProgress by remember {
        derivedStateOf {
            if (lazyListState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (lazyListState.firstVisibleItemScrollOffset / collapseRangePx).coerceIn(0f, 1f)
            }
        }
    }

    val isPlaylistPlaying by remember(songs, currentMediaId, shouldBePlaying) {
        derivedStateOf {
            shouldBePlaying && currentMediaId != null && songs.any { it.id == currentMediaId }
        }
    }

    var isRenaming by rememberSaveable { mutableStateOf(false) }
    if (isRenaming) {
        TextFieldDialog(
            hintText = "Enter the playlist name",
            initialTextInput = playlistWithSongs?.playlist?.name ?: "",
            onDismiss = { isRenaming = false },
            onDone = { text ->
                val trimmed = text.trim()
                if (trimmed.isNotEmpty()) {
                    query {
                        playlistWithSongs?.playlist?.copy(name = trimmed)?.let(Database::update)
                    }
                }
            }
        )
    }

    var isDeleting by rememberSaveable { mutableStateOf(false) }
    if (isDeleting) {
        ConfirmationDialog(
            text = "Do you really want to delete this playlist?",
            onDismiss = { isDeleting = false },
            onConfirm = {
                query {
                    playlistWithSongs?.playlist?.let(Database::delete)
                }
                onDelete()
            }
        )
    }

    val thumbnailSizeDp = Dimensions.thumbnails.song
    val thumbnailSizePx = thumbnailSizeDp.px
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
    val playerAwareBottomPadding = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Bottom)
        .asPaddingValues()
        .calculateBottomPadding()

    val pinnedTopBarContainer = lerp(
        Color.Transparent,
        lerp(colorPalette.background0, atmosphericColor, 0.14f).copy(alpha = 0.96f),
        topBarCollapseProgress
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colorPalette.background0,
        topBar = {
            Surface(
                color = pinnedTopBarContainer,
                shadowElevation = if (topBarCollapseProgress > 0.85f) 4.dp else 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = statusBarPadding.calculateTopPadding())
                        .height(56.dp)
                        .padding(horizontal = 8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colorPalette.background0.copy(alpha = 0.45f * (1f - topBarCollapseProgress)))
                            .animatedClickable(onClick = onBack)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.chevron_back),
                            contentDescription = "Back",
                            colorFilter = ColorFilter.tint(colorPalette.text),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    BasicText(
                        text = playlistName,
                        style = typography.m.bold.color(colorPalette.text),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                alpha = ((topBarCollapseProgress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                            }
                    )

                    HeaderIconButton(
                        icon = if (isSearchVisible) R.drawable.close else R.drawable.search,
                        color = if (isSearchVisible) colorPalette.accent else colorPalette.text,
                        onClick = {
                            if (isSearchVisible) {
                                isSearchVisible = false
                                searchQuery = ""
                            } else {
                                isSearchVisible = true
                            }
                        }
                    )

                    HeaderIconButton(
                        icon = R.drawable.pencil,
                        color = colorPalette.text,
                        onClick = { isRenaming = true }
                    )

                    HeaderIconButton(
                        icon = R.drawable.trash,
                        color = colorPalette.text,
                        onClick = { isDeleting = true }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorPalette.background0)
        ) {
            ReorderingLazyColumn(
                reorderingState = reorderingState,
                contentPadding = PaddingValues(
                    top = 0.dp,
                    bottom = playerAwareBottomPadding + 84.dp
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                // Spotify-style Atmospheric Hero Header + Controls + Inline Search Filter
                item(key = "spotify-playlist-hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to atmosphericColor.copy(alpha = 0.52f),
                                    0.55f to atmosphericColor.copy(alpha = 0.20f),
                                    1.0f to colorPalette.background0
                                )
                            )
                            .padding(
                                top = innerPadding.calculateTopPadding() + 8.dp,
                                start = 16.dp,
                                end = 16.dp,
                                bottom = 12.dp
                            )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Centered Spotify-style Playlist Cover Art (2x2 Collage or Single Cover)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .size(208.dp)
                                    .shadow(
                                        elevation = 18.dp,
                                        shape = RoundedCornerShape(16.dp),
                                        ambientColor = Color.Black.copy(alpha = 0.5f),
                                        spotColor = Color.Black.copy(alpha = 0.6f)
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colorPalette.background2)
                            ) {
                                when {
                                    artworkUrls.size >= 4 -> {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            Row(modifier = Modifier.weight(1f)) {
                                                AsyncImage(
                                                    model = artworkUrls[0],
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                )
                                                AsyncImage(
                                                    model = artworkUrls[1],
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                )
                                            }
                                            Row(modifier = Modifier.weight(1f)) {
                                                AsyncImage(
                                                    model = artworkUrls[2],
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                )
                                                AsyncImage(
                                                    model = artworkUrls[3],
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                )
                                            }
                                        }
                                    }

                                    primaryArtworkUrl != null -> {
                                        AsyncImage(
                                            model = primaryArtworkUrl,
                                            contentDescription = playlistName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    else -> {
                                        Image(
                                            painter = painterResource(R.drawable.musical_notes),
                                            contentDescription = null,
                                            colorFilter = ColorFilter.tint(colorPalette.textDisabled),
                                            modifier = Modifier.size(64.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Left-aligned Playlist Title & Track Count
                            BasicText(
                                text = playlistName,
                                style = typography.l.bold.color(colorPalette.text),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            BasicText(
                                text = if (songs.size == 1) {
                                    "Local Playlist • 1 song"
                                } else {
                                    "Local Playlist • ${songs.size} songs"
                                },
                                style = typography.xs.medium.secondary,
                                maxLines = 1
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Spotify Action Row: Utility Pills Left, Shuffle + Circular Accent Play FAB Right
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Enqueue All Button
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(colorPalette.background2.copy(alpha = 0.78f))
                                        .border(
                                            1.dp,
                                            colorPalette.textDisabled.copy(alpha = 0.22f),
                                            CircleShape
                                        )
                                        .animatedClickable {
                                            val items = songs.map(Song::asMediaItem)
                                                .withPlayingFrom("playlist", playlistName)
                                            if (items.isNotEmpty()) {
                                                items.forEach { binder?.player?.enqueue(it) }
                                                context.toast("Added ${items.size} songs to queue")
                                            }
                                        }
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.add),
                                        contentDescription = "Add to queue",
                                        colorFilter = ColorFilter.tint(colorPalette.text),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // Filter / Search Pill Button
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSearchVisible) {
                                                colorPalette.accent.copy(alpha = 0.18f)
                                            } else {
                                                colorPalette.background2.copy(alpha = 0.78f)
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            if (isSearchVisible) {
                                                colorPalette.accent.copy(alpha = 0.5f)
                                            } else {
                                                colorPalette.textDisabled.copy(alpha = 0.22f)
                                            },
                                            CircleShape
                                        )
                                        .animatedClickable {
                                            if (isSearchVisible) {
                                                isSearchVisible = false
                                                searchQuery = ""
                                            } else {
                                                isSearchVisible = true
                                            }
                                        }
                                        .padding(horizontal = 14.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.search),
                                        contentDescription = "Find in playlist",
                                        colorFilter = ColorFilter.tint(
                                            if (isSearchVisible) colorPalette.accent else colorPalette.text
                                        ),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    BasicText(
                                        text = "Find",
                                        style = typography.xs.semiBold.color(
                                            if (isSearchVisible) colorPalette.accent else colorPalette.text
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                // Shuffle Button
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(colorPalette.background2.copy(alpha = 0.85f))
                                        .animatedClickable {
                                            val mediaItems = songs.map(Song::asMediaItem)
                                                .withPlayingFrom("playlist", playlistName)
                                            if (mediaItems.isNotEmpty()) {
                                                binder?.stopRadio()
                                                binder?.player?.forcePlayFromBeginning(mediaItems.shuffled())
                                            }
                                        }
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.shuffle),
                                        contentDescription = "Shuffle playlist",
                                        colorFilter = ColorFilter.tint(colorPalette.accent),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Large Circular Spotify Play / Pause Button
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .shadow(8.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(colorPalette.accent)
                                        .animatedClickable {
                                            if (isPlaylistPlaying) {
                                                binder?.player?.pause()
                                            } else if (currentMediaId != null && songs.any { it.id == currentMediaId }) {
                                                binder?.player?.play()
                                            } else {
                                                val mediaItems = songs.map(Song::asMediaItem)
                                                    .withPlayingFrom("playlist", playlistName)
                                                if (mediaItems.isNotEmpty()) {
                                                    binder?.stopRadio()
                                                    binder?.player?.forcePlayFromBeginning(mediaItems)
                                                }
                                            }
                                        }
                                ) {
                                    Image(
                                        painter = painterResource(
                                            if (isPlaylistPlaying) R.drawable.pause else R.drawable.play
                                        ),
                                        contentDescription = if (isPlaylistPlaying) "Pause" else "Play",
                                        colorFilter = ColorFilter.tint(colorPalette.onAccent),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            // Expandable Inline Search Bar
                            AnimatedVisibility(
                                visible = isSearchVisible,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = "Find in playlist",
                                            style = typography.xs.secondary
                                        )
                                    },
                                    leadingIcon = {
                                        Image(
                                            painter = painterResource(R.drawable.search),
                                            contentDescription = null,
                                            colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = if (searchQuery.isNotEmpty()) {
                                        {
                                            HeaderIconButton(
                                                icon = R.drawable.close,
                                                color = colorPalette.textSecondary,
                                                onClick = { searchQuery = "" }
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = colorPalette.text,
                                        unfocusedTextColor = colorPalette.text,
                                        focusedContainerColor = colorPalette.background2.copy(alpha = 0.85f),
                                        unfocusedContainerColor = colorPalette.background2.copy(alpha = 0.65f),
                                        focusedBorderColor = colorPalette.accent,
                                        unfocusedBorderColor = Color.Transparent,
                                        cursorColor = colorPalette.accent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp)
                                )
                            }
                        }
                    }
                }

                // Empty State
                if (songs.isEmpty() && playlistWithSongs != null) {
                    item(key = "local-playlist-empty") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(colorPalette.background2)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.musical_notes),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Text(
                                text = "Let's start building your playlist",
                                style = typography.s.bold.color(colorPalette.text),
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Add songs from any track menu to see them here.",
                                style = typography.xs.secondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (filteredSongs.isEmpty() && searchQuery.isNotBlank()) {
                    item(key = "local-playlist-no-matches") {
                        Text(
                            text = "No matching tracks for \"$searchQuery\"",
                            style = typography.xs.secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 36.dp)
                        )
                    }
                }

                // Spotify-style Clean Song Rows
                itemsIndexed(
                    items = filteredSongs,
                    key = { displayIndex, entry -> "local_pl_${entry.originalIndex}_${entry.song.id}_$displayIndex" }
                ) { displayIndex, entry ->
                    val song = entry.song
                    val originalIndex = entry.originalIndex
                    val isPlayingThisSong = currentMediaId == song.id
                    val canReorder = searchQuery.isBlank()

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .then(
                                if (canReorder) {
                                    Modifier
                                        .animateItemPlacement(this, reorderingState = reorderingState)
                                        .draggedItem(reorderingState = reorderingState, index = displayIndex)
                                } else {
                                    Modifier
                                }
                            )
                            .fillMaxWidth()
                            .background(
                                if (isPlayingThisSong) {
                                    colorPalette.accent.copy(alpha = 0.08f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .animatedCombinedClickable(
                                onLongClick = {
                                    menuState.display {
                                        InPlaylistMediaItemMenu(
                                            playlistId = playlistId,
                                            positionInPlaylist = originalIndex,
                                            onDismiss = menuState::hide,
                                            song = song,
                                        )
                                    }
                                },
                                onClick = {
                                    if (isPlayingThisSong) {
                                        if (shouldBePlaying) {
                                            binder?.player?.pause()
                                        } else {
                                            binder?.player?.play()
                                        }
                                    } else {
                                        binder?.stopRadio()
                                        binder?.player?.forcePlayAtIndex(
                                            songs.map(Song::asMediaItem)
                                                .withPlayingFrom("playlist", playlistName),
                                            originalIndex
                                        )
                                    }
                                }
                            )
                            .padding(start = 6.dp, end = 8.dp)
                    ) {
                        SongItem(
                            song = song,
                            thumbnailSizeDp = thumbnailSizeDp,
                            thumbnailSizePx = thumbnailSizePx,
                            onThumbnailContent = {
                                musicBarsTransition.AnimatedVisibility(
                                    visible = { it == song.id },
                                    enter = fadeIn(tween(400)),
                                    exit = fadeOut(tween(400))
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .background(
                                                color = Color.Black.copy(alpha = 0.5f),
                                                shape = thumbnailShape
                                            )
                                            .size(Dimensions.thumbnails.song)
                                    ) {
                                        if (shouldBePlaying) {
                                            MusicBars(
                                                color = colorPalette.accent,
                                                modifier = Modifier.height(24.dp)
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(R.drawable.play),
                                                contentDescription = null,
                                                colorFilter = ColorFilter.tint(colorPalette.onOverlay),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            trailingContent = {
                                if (canReorder) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .reorder(reorderingState = reorderingState, index = displayIndex)
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.reorder),
                                            contentDescription = "Reorder",
                                            colorFilter = ColorFilter.tint(colorPalette.textDisabled),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (songs.isNotEmpty()) {
                FloatingActionsContainerWithScrollToTop(
                    lazyListState = lazyListState,
                    iconId = R.drawable.shuffle,
                    onClick = {
                        val mediaItems = songs.map(Song::asMediaItem)
                            .withPlayingFrom("playlist", playlistName)
                        if (mediaItems.isNotEmpty()) {
                            binder?.stopRadio()
                            binder?.player?.forcePlayFromBeginning(mediaItems.shuffled())
                        }
                    }
                )
            }
        }
    }
}