package com.nanerbs25.vimusicrevamped.ui.screens.playlist

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.get
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.ShimmerHost
import com.nanerbs25.vimusicrevamped.ui.components.themed.NonQueuedMediaItemMenu
import com.nanerbs25.vimusicrevamped.ui.components.themed.ScrollingText
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedCombinedClickable
import com.nanerbs25.vimusicrevamped.ui.items.SongItemPlaceholder
import com.nanerbs25.vimusicrevamped.ui.styling.Dimensions
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.px
import com.nanerbs25.vimusicrevamped.utils.asMediaItem
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.enqueue
import com.nanerbs25.vimusicrevamped.utils.forcePlayAtIndex
import com.nanerbs25.vimusicrevamped.utils.forcePlayFromBeginning
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import com.nanerbs25.vimusicrevamped.utils.thumbnail
import com.nanerbs25.vimusicrevamped.utils.toast
import com.nanerbs25.vimusicrevamped.utils.withPlayingFrom
import it.vfsfitvnm.innertube.Innertube
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun Innertube.PlaylistOrAlbumPage?.isAlbumPage(browseId: String): Boolean {
    return browseId.startsWith("MPRE") ||
            browseId.startsWith("OLAK") ||
            this?.authors?.any {
                val name = it.name?.trim()
                name.equals("Album", ignoreCase = true) ||
                        name.equals("EP", ignoreCase = true) ||
                        name.equals("Single", ignoreCase = true)
            } == true
}

internal fun Innertube.PlaylistOrAlbumPage.resolvedAuthorsText(isAlbum: Boolean): String {
    val headerAuthors = authors
        ?.mapNotNull { it.name?.trim()?.removePrefix("by ")?.trim() }
        ?.filter { text ->
            text.isNotBlank() &&
                    text != "•" &&
                    text != "·" &&
                    !text.equals("Playlist", ignoreCase = true) &&
                    !text.equals("Album", ignoreCase = true) &&
                    !text.equals("EP", ignoreCase = true) &&
                    !text.equals("Single", ignoreCase = true) &&
                    !text.contains("songs", ignoreCase = true) &&
                    !text.contains("tracks", ignoreCase = true) &&
                    !text.contains("views", ignoreCase = true) &&
                    !text.matches(Regex("""^\d{4}$"""))
        }
        ?.distinct()
        .orEmpty()

    if (headerAuthors.isNotEmpty()) {
        return headerAuthors.joinToString(", ")
    }

    if (isAlbum) {
        val trackAuthors = songsPage?.items
            .orEmpty()
            .flatMap { song -> song.authors.orEmpty() }
            .mapNotNull { it.name?.trim()?.takeIf(String::isNotBlank) }
            .distinct()
        if (trackAuthors.isNotEmpty()) {
            return trackAuthors.take(3).joinToString(", ")
        }
    }

    return ""
}

private fun parsePlaylistDurationSeconds(durationText: String?): Long {
    if (durationText.isNullOrBlank()) return 0L
    val parts = durationText.trim().split(':').mapNotNull { it.toLongOrNull() }
    return when (parts.size) {
        2 -> parts[0] * 60L + parts[1]
        3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
        else -> 0L
    }
}

private fun formatPlaylistSummary(songs: List<Innertube.SongItem>): String? {
    if (songs.isEmpty()) return null
    val countLabel = if (songs.size == 1) "1 song" else "${songs.size} songs"
    val totalSeconds = songs.sumOf { parsePlaylistDurationSeconds(it.durationText) }
    if (totalSeconds <= 0L) return countLabel

    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val runtimeLabel = when {
        hours > 0L && minutes > 0L -> "$hours hr $minutes min"
        hours > 0L -> "$hours hr"
        minutes > 0L -> "$minutes min"
        else -> "$totalSeconds sec"
    }
    return "$countLabel • $runtimeLabel"
}

private fun extractPlaylistAtmosphericColor(bitmap: Bitmap, fallback: Color): Color {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return fallback

    var rSum = 0.0
    var gSum = 0.0
    var bSum = 0.0
    var weightSum = 0.0
    val hsl = FloatArray(3)

    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = bitmap[x, y]
            if (android.graphics.Color.alpha(pixel) < 128) continue

            ColorUtils.colorToHSL(pixel, hsl)
            val saturation = hsl[1]
            val lightness = hsl[2]
            if (lightness !in 0.06f..0.92f) continue

            val weight = 0.25 + saturation * 1.75
            rSum += android.graphics.Color.red(pixel) * weight
            gSum += android.graphics.Color.green(pixel) * weight
            bSum += android.graphics.Color.blue(pixel) * weight
            weightSum += weight
        }
    }

    if (weightSum <= 0.0) return fallback

    val avgColor = android.graphics.Color.rgb(
        (rSum / weightSum).toInt().coerceIn(0, 255),
        (gSum / weightSum).toInt().coerceIn(0, 255),
        (bSum / weightSum).toInt().coerceIn(0, 255)
    )
    ColorUtils.colorToHSL(avgColor, hsl)
    hsl[1] = (hsl[1] * 0.85f).coerceIn(0.14f, 0.55f)
    hsl[2] = 0.20f
    return Color(ColorUtils.HSLToColor(hsl))
}

@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Composable
fun PlaylistSongList(
    browseId: String,
    playlistPage: Innertube.PlaylistOrAlbumPage?,
    modifier: Modifier = Modifier,
    isSavedToLibrary: Boolean = false,
    onSaveClick: () -> Unit = {},
    onBack: () -> Unit = {},
    onMenuClick: () -> Unit = {}
) {
    val (colorPalette, typography) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val focusManager = LocalFocusManager.current

    val isAlbum = remember(browseId, playlistPage?.authors) {
        playlistPage.isAlbumPage(browseId)
    }
    val songs = playlistPage?.songsPage?.items.orEmpty()
    var filterQuery by rememberSaveable(browseId) { mutableStateOf("") }

    val indexedSongs = remember(songs) {
        songs.mapIndexed { index, song -> index to song }
    }

    val filteredSongs = remember(indexedSongs, filterQuery) {
        val trimmed = filterQuery.trim()
        if (trimmed.isEmpty()) {
            indexedSongs
        } else {
            indexedSongs.filter { (_, song) ->
                val titleMatch = song.info?.name?.contains(trimmed, ignoreCase = true) == true
                val artistMatch = song.authors?.any { author ->
                    author.name?.contains(trimmed, ignoreCase = true) == true
                } == true
                titleMatch || artistMatch
            }
        }
    }

    var currentMediaId by remember(binder) {
        mutableStateOf<String?>(binder?.player?.currentMediaItem?.mediaId)
    }

    DisposableEffect(binder) {
        val player = binder?.player ?: return@DisposableEffect onDispose {}
        currentMediaId = player.currentMediaItem?.mediaId
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentMediaId = mediaItem?.mediaId
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    val thumbnailUrl = playlistPage?.thumbnail?.url
    var rawDominantColor by remember(thumbnailUrl, colorPalette.background1) {
        mutableStateOf(colorPalette.background1)
    }

    LaunchedEffect(thumbnailUrl) {
        val url = thumbnailUrl ?: return@LaunchedEffect
        val extracted: Color? = withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(url.thumbnail(128))
                    .size(48)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request) as? SuccessResult
                val bitmap = (result?.drawable as? BitmapDrawable)?.bitmap
                bitmap?.let { extractPlaylistAtmosphericColor(it, colorPalette.background1) }
            } catch (_: Exception) {
                null
            }
        }
        if (extracted != null) {
            rawDominantColor = extracted
        }
    }

    val atmosphericColor by animateColorAsState(
        targetValue = rawDominantColor,
        animationSpec = tween(durationMillis = 450),
        label = "playlistAtmosphericColor"
    )

    val accentContentColor = remember(colorPalette.accent) {
        if (colorPalette.accent.luminance() > 0.5f) Color(0xFF121212) else Color.White
    }

    val mediaItems = remember(songs, playlistPage?.title, isAlbum) {
        songs
            .map(Innertube.SongItem::asMediaItem)
            .withPlayingFrom(if (isAlbum) "album" else "playlist", playlistPage?.title)
    }

    val summaryText = remember(songs) { formatPlaylistSummary(songs) }
    val shareUrl = remember(playlistPage?.url, browseId, isAlbum) {
        playlistPage?.url?.takeIf { it.isNotBlank() }
            ?: if (isAlbum) {
                "https://music.youtube.com/browse/$browseId"
            } else {
                "https://music.youtube.com/playlist?list=${browseId.removePrefix("VL")}"
            }
    }

    val topInset = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val bottomEndInsets = LocalPlayerAwareWindowInsets.current
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.End)
        .asPaddingValues()
    val endInset = bottomEndInsets.calculateEndPadding(layoutDirection)

    val topBarBarHeight = 56.dp
    val totalTopBarHeight = topInset + topBarBarHeight
    val totalTopBarHeightPx = with(density) { totalTopBarHeight.toPx() }
    val artworkSize = 216.dp
    val artworkCollapseRangePx = with(density) { (artworkSize + 20.dp).toPx() }
    val titleRevealStartPx = with(density) { (artworkSize + 28.dp).toPx() }
    val titleRevealEndPx = with(density) { (artworkSize + 84.dp).toPx() }

    val lazyListState = rememberLazyListState()
    var containerTopInRootPx by remember { mutableFloatStateOf(0f) }
    var inlinePlayTopInRootPx by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }

    val scrollOffsetPx by remember {
        derivedStateOf {
            if (lazyListState.firstVisibleItemIndex > 0) {
                Float.MAX_VALUE
            } else {
                lazyListState.firstVisibleItemScrollOffset.toFloat()
            }
        }
    }

    val artworkCollapseProgress by remember {
        derivedStateOf {
            (scrollOffsetPx / artworkCollapseRangePx).coerceIn(0f, 1f)
        }
    }

    val topBarRevealProgress by remember {
        derivedStateOf {
            ((scrollOffsetPx - titleRevealStartPx) / (titleRevealEndPx - titleRevealStartPx))
                .coerceIn(0f, 1f)
        }
    }

    val threeDotAlpha by remember {
        derivedStateOf {
            (1f - topBarRevealProgress * 1.35f).coerceIn(0f, 1f)
        }
    }

    val isPlayPinned by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 0 ||
                    (inlinePlayTopInRootPx - containerTopInRootPx) <= totalTopBarHeightPx
        }
    }

    val onPlayAll: () -> Unit = {
        if (mediaItems.isNotEmpty()) {
            binder?.stopRadio()
            binder?.player?.forcePlayFromBeginning(mediaItems)
        }
    }

    val onShuffleAll: () -> Unit = {
        if (mediaItems.isNotEmpty()) {
            binder?.stopRadio()
            binder?.player?.forcePlayFromBeginning(mediaItems.shuffled())
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorPalette.background0)
            .onGloballyPositioned { coords ->
                containerTopInRootPx = coords.positionInRoot().y
            }
    ) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                end = endInset,
                bottom = bottomEndInsets.calculateBottomPadding() + 28.dp
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Atmospheric Gradient Hero + Action Controls + Filter Search Bar
            item(key = "playlist-hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0.0f to atmosphericColor,
                                0.68f to atmosphericColor.copy(alpha = 0.42f),
                                1.0f to colorPalette.background0
                            )
                        )
                        .padding(top = totalTopBarHeight + 4.dp, bottom = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        // Centered Square Artwork (scales down & fades as you scroll)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(artworkSize)
                                    .graphicsLayer {
                                        val scale = 1f - 0.28f * artworkCollapseProgress
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = (1f - artworkCollapseProgress * 1.25f).coerceIn(0f, 1f)
                                        translationY = if (scrollOffsetPx < Float.MAX_VALUE) {
                                            scrollOffsetPx * 0.35f
                                        } else {
                                            0f
                                        }
                                    }
                                    .shadow(
                                        elevation = 18.dp,
                                        shape = RoundedCornerShape(8.dp),
                                        clip = false
                                    )
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colorPalette.background2)
                            ) {
                                if (!thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = thumbnailUrl.thumbnail(artworkSize.px),
                                        contentDescription = playlistPage?.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(R.drawable.disc),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                            }
                        }

                        // Left-Aligned Title
                        BasicText(
                            text = playlistPage?.title.orEmpty().ifBlank { if (isAlbum) "Album" else "Playlist" },
                            style = typography.l.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                lineHeight = 28.sp,
                                color = colorPalette.text
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                alpha = (1f - topBarRevealProgress * 0.45f).coerceIn(0.55f, 1f)
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Creator / Artist Row
                        val authorsText = remember(playlistPage, isAlbum) {
                            playlistPage?.resolvedAuthorsText(isAlbum).orEmpty()
                        }
                        if (authorsText.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BasicText(
                                    text = authorsText,
                                    style = typography.xs.bold.color(colorPalette.text),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        // Subtitle: "Playlist/Album • Year • N songs"
                        val metaLine = remember(isAlbum, playlistPage?.year, songs.size) {
                            listOfNotNull(
                                if (isAlbum) "Album" else "Playlist",
                                playlistPage?.year?.takeIf { it.isNotBlank() },
                                if (songs.isNotEmpty()) "${songs.size} songs" else null
                            ).joinToString(" • ")
                        }
                        BasicText(
                            text = metaLine,
                            style = typography.xxs.medium.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Action Row: [Save] [Enqueue] [Share] <--- [Shuffle] [Play]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Import / Save to Library Toggle
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSavedToLibrary) colorPalette.accent else Color.Transparent
                                    )
                                    .border(
                                        width = if (isSavedToLibrary) 0.dp else 1.5.dp,
                                        color = if (isSavedToLibrary) {
                                            Color.Transparent
                                        } else {
                                            colorPalette.textSecondary.copy(alpha = 0.65f)
                                        },
                                        shape = CircleShape
                                    )
                                    .animatedClickable(onClick = onSaveClick)
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isSavedToLibrary) R.drawable.checkmark else R.drawable.add
                                    ),
                                    contentDescription = if (isSavedToLibrary) "Saved" else "Save playlist",
                                    tint = if (isSavedToLibrary) accentContentColor else colorPalette.text,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Enqueue All
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(
                                        BorderStroke(1.5.dp, colorPalette.textSecondary.copy(alpha = 0.65f)),
                                        CircleShape
                                    )
                                    .animatedClickable {
                                        if (mediaItems.isNotEmpty()) {
                                            binder?.stopRadio()
                                            binder?.player?.enqueue(mediaItems)
                                            context.toast(
                                                if (isAlbum) "Added album to queue" else "Added playlist to queue"
                                            )
                                        }
                                    }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.enqueue),
                                    contentDescription = "Enqueue",
                                    tint = colorPalette.text,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Share
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .animatedClickable {
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareUrl)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, null))
                                    }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.share_social),
                                    contentDescription = "Share",
                                    tint = colorPalette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            // Shuffle
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .animatedClickable(onClick = onShuffleAll)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.shuffle),
                                    contentDescription = "Shuffle",
                                    tint = colorPalette.textSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Inline Hero Play Button (hands off to pinned top-bar Play button on scroll)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(52.dp)
                                    .onGloballyPositioned { coords ->
                                        inlinePlayTopInRootPx = coords.positionInRoot().y
                                    }
                                    .alpha(if (isPlayPinned) 0f else 1f)
                                    .clip(CircleShape)
                                    .background(colorPalette.accent)
                                    .animatedClickable(onClick = onPlayAll)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.play),
                                    contentDescription = "Play",
                                    colorFilter = ColorFilter.tint(accentContentColor),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Filter Search Bar
                        val searchBarShape = RoundedCornerShape(14.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(searchBarShape)
                                .background(colorPalette.background2.copy(alpha = 0.78f))
                                .padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.search),
                                contentDescription = "Filter songs",
                                tint = colorPalette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )

                            BasicTextField(
                                value = filterQuery,
                                onValueChange = { filterQuery = it },
                                singleLine = true,
                                textStyle = typography.xs.medium.color(colorPalette.text),
                                cursorBrush = SolidColor(colorPalette.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { focusManager.clearFocus() }
                                ),
                                decorationBox = { innerTextField ->
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (filterQuery.isEmpty()) {
                                            BasicText(
                                                text = if (isAlbum) "Find in album" else "Find in playlist",
                                                style = typography.xs.secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            if (filterQuery.isNotEmpty()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(colorPalette.background1.copy(alpha = 0.7f))
                                        .animatedClickable {
                                            filterQuery = ""
                                            focusManager.clearFocus()
                                        }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = "Clear filter",
                                        tint = colorPalette.textSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Filtered Tracklist Rows
            itemsIndexed(
                items = filteredSongs,
                key = { index, (originalIndex, song) ->
                    "${originalIndex}_${song.key.ifEmpty { "track" }}_$index"
                },
                contentType = { _, _ -> "song" }
            ) { _, (originalIndex, song) ->
                val mediaItem = remember(song) { song.asMediaItem }
                val isPlaying = currentMediaId == mediaItem.mediaId
                val isDownloaded = remember(mediaItem.mediaId) {
                    File(context.filesDir, "downloads/${mediaItem.mediaId}.cache").exists()
                }

                SpotifyPlaylistTrackRow(
                    song = song,
                    isPlaying = isPlaying,
                    isDownloaded = isDownloaded,
                    onClick = {
                        if (mediaItems.isNotEmpty()) {
                            binder?.stopRadio()
                            binder?.player?.forcePlayAtIndex(mediaItems, originalIndex)
                        }
                    },
                    onOptionsClick = {
                        menuState.display {
                            NonQueuedMediaItemMenu(
                                onDismiss = menuState::hide,
                                mediaItem = mediaItem,
                            )
                        }
                    }
                )
            }

            // Empty state when filter matches nothing
            if (playlistPage != null && songs.isNotEmpty() && filteredSongs.isEmpty()) {
                item(key = "filter-empty") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp)
                    ) {
                        BasicText(
                            text = "No songs matching \"${filterQuery.trim()}\"",
                            style = typography.s.semiBold.secondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colorPalette.background2)
                                .animatedClickable { filterQuery = "" }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            BasicText(
                                text = "Clear filter",
                                style = typography.xs.semiBold.color(colorPalette.accent)
                            )
                        }
                    }
                }
            }

            // Loading shimmer
            if (playlistPage == null) {
                item(key = "loading") {
                    ShimmerHost(modifier = Modifier.fillParentMaxSize()) {
                        repeat(6) {
                            SongItemPlaceholder(thumbnailSizeDp = Dimensions.thumbnails.song)
                        }
                    }
                }
            }

            // 3. Runtime Footer ("25 songs • 1 hr 24 min")
            if (summaryText != null && filterQuery.isBlank()) {
                item(key = "playlist-runtime-summary") {
                    BasicText(
                        text = summaryText,
                        style = typography.xs.medium.color(colorPalette.text),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                    )
                }
            }
        }

        // 4. Collapsing Top Bar + Back Button + Fading Three-Dot Menu
        val collapsedBarColor = remember(atmosphericColor, colorPalette.background0) {
            lerp(colorPalette.background0, atmosphericColor, 0.82f)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(2f)
                .fillMaxWidth()
                .height(totalTopBarHeight)
                .background(collapsedBarColor.copy(alpha = topBarRevealProgress))
                .padding(top = topInset)
                .padding(horizontal = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        (if (colorPalette.isDark) Color.Black else Color.White).copy(
                            alpha = 0.38f * (1f - topBarRevealProgress)
                        )
                    )
                    .animatedClickable(onClick = onBack)
            ) {
                Icon(
                    painter = painterResource(R.drawable.chevron_back),
                    contentDescription = "Back",
                    tint = lerp(
                        if (colorPalette.isDark) Color.White else colorPalette.text,
                        colorPalette.text,
                        topBarRevealProgress
                    ),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            ScrollingText(
                text = playlistPage?.title.orEmpty().ifBlank { if (isAlbum) "Album" else "Playlist" },
                style = typography.m.semiBold.color(colorPalette.text),
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (isPlayPinned) 64.dp else 8.dp)
                    .graphicsLayer {
                        alpha = topBarRevealProgress
                        translationY = (1f - topBarRevealProgress) * with(density) { 10.dp.toPx() }
                    }
            )

            if (threeDotAlpha > 0.01f) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .graphicsLayer {
                            alpha = threeDotAlpha
                            val scale = 0.82f + 0.18f * threeDotAlpha
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.38f))
                        .animatedClickable(onClick = onMenuClick)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ellipsis_horizontal),
                        contentDescription = "More options",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 5. Pinned Floating Play FAB (docks to bottom-right of top bar once action row scrolls past)
        if (isPlayPinned) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(3f)
                    .offset {
                        IntOffset(
                            x = -with(density) { 16.dp.toPx() }.roundToInt(),
                            y = (totalTopBarHeightPx - with(density) { 26.dp.toPx() }).roundToInt()
                        )
                    }
                    .size(52.dp)
                    .shadow(elevation = 8.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(colorPalette.accent)
                    .animatedClickable(onClick = onPlayAll)
            ) {
                Image(
                    painter = painterResource(R.drawable.play),
                    contentDescription = "Play",
                    colorFilter = ColorFilter.tint(accentContentColor),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@ExperimentalFoundationApi
@Composable
private fun SpotifyPlaylistTrackRow(
    song: Innertube.SongItem,
    isPlaying: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, typography) = LocalAppearance.current
    val trackTitle = song.info?.name.orEmpty().ifBlank { "Unknown track" }
    val artistsText = remember(song.authors) {
        song.authors
            ?.mapNotNull { it.name?.takeIf(String::isNotBlank) }
            ?.joinToString(", ")
            .orEmpty()
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .animatedCombinedClickable(
                onClick = onClick,
                onLongClick = onOptionsClick
            )
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    ) {
        // Track Thumbnail (46.dp rounded square)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colorPalette.background2)
        ) {
            val thumbUrl = song.thumbnail?.url
            if (!thumbUrl.isNullOrBlank()) {
                AsyncImage(
                    model = thumbUrl.thumbnail(46.dp.px),
                    contentDescription = trackTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.musical_notes),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
        ) {
            BasicText(
                text = trackTitle,
                style = typography.s.semiBold.color(
                    if (isPlaying) colorPalette.accent else colorPalette.text
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isDownloaded) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(colorPalette.accent)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.download),
                            contentDescription = "Downloaded",
                            tint = if (colorPalette.accent.luminance() > 0.5f) {
                                Color(0xFF121212)
                            } else {
                                Color.White
                            },
                            modifier = Modifier.size(9.dp)
                        )
                    }
                }

                BasicText(
                    text = artistsText,
                    style = typography.xs.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        song.durationText?.takeIf { it.isNotBlank() && it != "0:00" }?.let { duration ->
            BasicText(
                text = duration,
                style = typography.xxs.secondary.medium,
                maxLines = 1,
                softWrap = false
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .animatedClickable(onClick = onOptionsClick)
        ) {
            Icon(
                painter = painterResource(R.drawable.ellipsis_horizontal),
                contentDescription = "Options",
                tint = colorPalette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}