package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.with
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import com.valentinilk.shimmer.shimmer
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.lyrics
import it.vfsfitvnm.kugou.KuGou
import com.nanerbs25.vimusicrevamped.Database
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.Lyrics
import com.nanerbs25.vimusicrevamped.transaction
import com.nanerbs25.vimusicrevamped.ui.components.LocalMenuState
import com.nanerbs25.vimusicrevamped.ui.components.themed.Menu
import com.nanerbs25.vimusicrevamped.ui.components.themed.MenuEntry
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextFieldDialog
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextPlaceholder
import com.nanerbs25.vimusicrevamped.ui.styling.DefaultDarkColorPalette
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.PureBlackColorPalette
import com.nanerbs25.vimusicrevamped.ui.styling.onOverlayShimmer
import com.nanerbs25.vimusicrevamped.utils.SynchronizedLyrics
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.isShowingSynchronizedLyricsKey
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.toast
import com.nanerbs25.vimusicrevamped.utils.verticalFadingEdge
import androidx.compose.animation.ExperimentalAnimationApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun Lyrics(
    mediaId: String,
    isDisplayed: Boolean,
    onDismiss: () -> Unit,
    size: Dp,
    mediaMetadataProvider: () -> MediaMetadata,
    durationProvider: () -> Long,
    ensureSongInserted: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isDisplayed,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val (colorPalette, typography) = LocalAppearance.current
        val context = LocalContext.current
        val menuState = LocalMenuState.current
        val currentView = LocalView.current

        var isShowingSynchronizedLyrics by rememberPreference(isShowingSynchronizedLyricsKey, false)
        var activeProvider by remember { mutableStateOf("LRCLib / KuGou") }

        var lyrics by remember {
            mutableStateOf<Lyrics?>(null)
        }

        val showSynchronizedLyrics = remember(isShowingSynchronizedLyrics, lyrics) {
            isShowingSynchronizedLyrics && lyrics?.synced?.isBlank() != true
        }

        var isEditing by remember(mediaId, showSynchronizedLyrics) {
            mutableStateOf(false)
        }

        var isError by remember(mediaId, showSynchronizedLyrics) {
            mutableStateOf(false)
        }

        val text = remember(lyrics, showSynchronizedLyrics) {
            if (showSynchronizedLyrics) lyrics?.synced else lyrics?.fixed
        }

        LaunchedEffect(mediaId, showSynchronizedLyrics) {
            runCatching {
                ensureSongInserted()
                withContext(Dispatchers.IO) {
                    Database.lyrics(mediaId)
                        .distinctUntilChanged()
                        .cancellable()
                        .collect { currentLyrics ->
                            isError = false
                            val isLocal = mediaId.startsWith("content://")
                            if (isLocal) {
                                lyrics = currentLyrics ?: Lyrics(songId = mediaId, fixed = "", synced = null)
                                return@collect
                            }

                            val mediaMetadata = mediaMetadataProvider()
                            var duration = withContext(Dispatchers.Main) {
                                durationProvider()
                            }

                            while (duration == C.TIME_UNSET) {
                                delay(100)
                                duration = withContext(Dispatchers.Main) {
                                    durationProvider()
                                }
                            }

                            val artist = mediaMetadata.artist?.toString().orEmpty()
                            val title = mediaMetadata.title?.toString().orEmpty()

                            if (currentLyrics?.fixed == null || currentLyrics.synced == null) {
                                lyrics = null
                                var activeProv = "LRCLib / KuGou"
                                val fixedResult = if (currentLyrics?.fixed == null) {
                                    Innertube.lyrics(videoId = mediaId)?.getOrNull()?.also {
                                        activeProv = "YouTube"
                                    }
                                } else currentLyrics.fixed

                                val syncedResult = if (currentLyrics?.synced == null) {
                                    KuGou.lyrics(
                                        artist = artist,
                                        title = title,
                                        duration = duration / 1000
                                    )?.getOrNull()?.let { result ->
                                        activeProv = result.provider
                                        result.lyrics.value
                                    }
                                } else currentLyrics.synced

                                activeProvider = activeProv

                                val newLyrics = Lyrics(
                                    songId = mediaId,
                                    fixed = fixedResult.orEmpty(),
                                    synced = syncedResult.orEmpty()
                                )

                                transaction {
                                    runCatching {
                                        ensureSongInserted()
                                        Database.upsert(newLyrics)
                                    }
                                }
                            } else {
                                lyrics = currentLyrics
                            }

                            if (
                                (showSynchronizedLyrics && lyrics?.synced?.isBlank() == true) ||
                                (!showSynchronizedLyrics && lyrics?.fixed?.isBlank() == true)
                            ) {
                                isError = true
                            }
                        }
                }
            }.exceptionOrNull()?.let {
                if (it is CancellationException) throw it else it.printStackTrace()
            }
        }

        if (isEditing) {
            TextFieldDialog(
                hintText = "Enter the lyrics",
                initialTextInput = text ?: "",
                singleLine = false,
                maxLines = 10,
                isTextInputValid = { true },
                onDismiss = { isEditing = false },
                onDone = {
                    transaction {
                        runCatching {
                            ensureSongInserted()
                            Database.upsert(
                                if (showSynchronizedLyrics) Lyrics(
                                    songId = mediaId,
                                    fixed = lyrics?.fixed,
                                    synced = it
                                ) else Lyrics(
                                    songId = mediaId,
                                    fixed = it,
                                    synced = lyrics?.synced
                                )
                            )
                        }
                    }
                }
            )
        }

        if (showSynchronizedLyrics) {
            DisposableEffect(Unit) {
                currentView.keepScreenOn = true
                onDispose {
                    currentView.keepScreenOn = false
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onDismiss() }
                    )
                }
                .fillMaxSize()
                .background(Color.Black.copy(0.8f))
        ) {
            AnimatedVisibility(
                visible = showSynchronizedLyrics || text != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    BasicText(
                        text = "Provider: $activeProvider",
                        style = typography.xxs.medium.color(Color.White)
                    )
                }
            }

            AnimatedVisibility(
                visible = isError,
                enter = slideInVertically { -it },
                exit = slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
            ) {
                BasicText(
                    text = "${if (showSynchronizedLyrics) "Synchronized l" else "L"}yrics are not available for this song",
                    style = typography.xs.center.medium.color(PureBlackColorPalette.text),
                    modifier = Modifier
                        .background(Color.Black.copy(0.4f))
                        .padding(all = 8.dp)
                        .fillMaxWidth()
                )
            }

            AnimatedContent(
                targetState = showSynchronizedLyrics,
                transitionSpec = { fadeIn() with fadeOut() }
            ) { synchronized ->
                if (synchronized) {
                    val density = LocalDensity.current
                    val player = LocalPlayerServiceBinder.current?.player
                        ?: return@AnimatedContent

                    val synchronizedLyrics = remember(text) {
                        text?.let { t ->
                            SynchronizedLyrics(t) {
                                player.currentPosition + 50
                            }
                        }
                    }

                    if (synchronizedLyrics != null) {
                        val lazyListState = rememberLazyListState(
                            synchronizedLyrics.index,
                            with(density) { size.roundToPx() } / 6
                        )

                        LaunchedEffect(synchronizedLyrics) {
                            val center = with(density) { size.roundToPx() } / 6

                            while (isActive) {
                                delay(50)
                                if (synchronizedLyrics.update()) {
                                    lazyListState.animateScrollToItem(
                                        synchronizedLyrics.index,
                                        center
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            state = lazyListState,
                            userScrollEnabled = false,
                            contentPadding = PaddingValues(vertical = size / 2),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .verticalFadingEdge()
                        ) {
                            itemsIndexed(items = synchronizedLyrics.sentences) { index, sentence ->
                                val isActiveLine = index == synchronizedLyrics.index
                                val currentPos = player.currentPosition
                                if (sentence.words.isNotEmpty() && isActiveLine) {
                                    androidx.compose.foundation.layout.Row(
                                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                                        modifier = Modifier
                                            .padding(vertical = 4.dp, horizontal = 32.dp)
                                            .fillMaxWidth()
                                    ) {
                                        for (word in sentence.words) {
                                            val isWordActive = currentPos >= word.timestamp
                                            BasicText(
                                                text = "${word.text} ",
                                                style = typography.xs.copy(fontSize = 21.sp).medium.color(
                                                    if (isWordActive) PureBlackColorPalette.text else PureBlackColorPalette.textDisabled
                                                )
                                            )
                                        }
                                    }
                                } else {
                                    BasicText(
                                        text = sentence.text,
                                        style = typography.xs.copy(fontSize = 21.sp).center.medium.color(
                                            if (isActiveLine) PureBlackColorPalette.text else PureBlackColorPalette.textDisabled
                                        ),
                                        modifier = Modifier
                                            .padding(vertical = 4.dp, horizontal = 32.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (text?.isNotEmpty() == true) {
                        BasicText(
                            text = text,
                            style = typography.xs.center.medium.color(PureBlackColorPalette.text),
                            modifier = Modifier
                                .verticalFadingEdge()
                                .verticalScroll(rememberScrollState())
                                .fillMaxWidth()
                                .padding(vertical = size / 4, horizontal = 32.dp)
                        )
                    }
                }
            }

            if (text == null && !isError) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .shimmer()
                ) {
                    repeat(4) {
                        TextPlaceholder(
                            color = colorPalette.onOverlayShimmer,
                            modifier = Modifier
                                .alpha(1f - it * 0.2f)
                        )
                    }
                }
            }

            Image(
                painter = painterResource(R.drawable.ellipsis_horizontal),
                contentDescription = null,
                colorFilter = ColorFilter.tint(DefaultDarkColorPalette.text),
                modifier = Modifier
                    .padding(all = 4.dp)
                    .clickable(
                        indication = rememberRipple(bounded = false),
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            menuState.display {
                                Menu {
                                    MenuEntry(
                                        icon = R.drawable.time,
                                        text = "Show ${if (isShowingSynchronizedLyrics) "un" else ""}synchronized lyrics",
                                        secondaryText = "Active: $activeProvider (LRCLib / KuGou / YouTube)",
                                        onClick = {
                                            menuState.hide()
                                            isShowingSynchronizedLyrics =
                                                !isShowingSynchronizedLyrics
                                        }
                                    )

                                    MenuEntry(
                                        icon = R.drawable.pencil,
                                        text = "Edit lyrics",
                                        onClick = {
                                            menuState.hide()
                                            isEditing = true
                                        }
                                    )

                                    MenuEntry(
                                        icon = R.drawable.search,
                                        text = "Search lyrics online",
                                        onClick = {
                                            menuState.hide()
                                            val mediaMetadata = mediaMetadataProvider()

                                            try {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_WEB_SEARCH).apply {
                                                        putExtra(
                                                            SearchManager.QUERY,
                                                            "${mediaMetadata.title} ${mediaMetadata.artist} lyrics"
                                                        )
                                                    }
                                                )
                                            } catch (e: ActivityNotFoundException) {
                                                context.toast("Couldn't find an application to browse the Internet")
                                            }
                                        }
                                    )

                                    MenuEntry(
                                        icon = R.drawable.download,
                                        text = "Fetch lyrics again",
                                        enabled = lyrics != null,
                                        onClick = {
                                            menuState.hide()
                                            transaction {
                                                runCatching {
                                                    ensureSongInserted()
                                                    Database.upsert(
                                                        if (isShowingSynchronizedLyrics) Lyrics(
                                                            songId = mediaId,
                                                            fixed = lyrics?.fixed,
                                                            synced = null
                                                        ) else Lyrics(
                                                            songId = mediaId,
                                                            fixed = null,
                                                            synced = lyrics?.synced
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    )
                    .padding(all = 8.dp)
                    .size(20.dp)
                    .align(Alignment.BottomEnd)
            )
        }
    }
}
