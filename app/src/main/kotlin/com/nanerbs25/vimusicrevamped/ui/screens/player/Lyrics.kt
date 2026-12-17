@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "TYPEALIAS_EXPANSION_DEPRECATION")

package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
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
import com.nanerbs25.vimusicrevamped.ui.components.themed.ValueSelectorDialog
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.ui.styling.PureBlackColorPalette
import com.nanerbs25.vimusicrevamped.ui.styling.onOverlayShimmer
import com.nanerbs25.vimusicrevamped.utils.SynchronizedLyrics
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.lyricsModeKey
import com.nanerbs25.vimusicrevamped.utils.lyricsProviderKey
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.rememberPreference
import com.nanerbs25.vimusicrevamped.utils.toast
import com.nanerbs25.vimusicrevamped.utils.verticalFadingEdge
import com.valentinilk.shimmer.shimmer
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.lyrics
import it.vfsfitvnm.kugou.BetterLyrics
import it.vfsfitvnm.kugou.KuGou
import it.vfsfitvnm.kugou.LrcLib
import it.vfsfitvnm.kugou.LyricsPlus
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val WORD_JOINER = "\u2060"
private val SyllableJoinerWithSpaceRegex = Regex("""\u2060\s+""")
private val LrcTimestampRegex = Regex("""\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?]""")
private val InlineWordTagRegex = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")

private fun String.cleanSyllableSpacing(): String =
    replace(SyllableJoinerWithSpaceRegex, "")
        .replace(WORD_JOINER, "")

private fun String.toPlainLyrics(): String =
    lineSequence()
        .map { line ->
            line.replace(LrcTimestampRegex, "")
                .replace(InlineWordTagRegex, "")
                .cleanSyllableSpacing()
                .trim()
        }
        .filter { it.isNotEmpty() }
        .joinToString("\n")

private data class ProviderFetchResult(
    val text: String,
    val providerLabel: String
)

private suspend inline fun <T : Any> safeCall(crossinline block: suspend () -> T?): T? = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (_: Throwable) {
    null
}

private suspend fun fetchFromSingleProvider(
    provider: String,
    artist: String,
    title: String,
    durationSec: Long,
    lyricsMode: Int
): ProviderFetchResult? = when (provider) {
    "LRCLib" -> {
        val wbw = if (lyricsMode == 0) {
            safeCall { LrcLib.wordByWordLyrics(artist, title, durationSec)?.value }
                ?.takeIf { it.isNotBlank() }
                ?.let { ProviderFetchResult(it, "LRCLib (Word-By-Word)") }
        } else null

        wbw ?: safeCall { LrcLib.lyrics(artist, title, durationSec)?.value }
            ?.takeIf { it.isNotBlank() }
            ?.let { ProviderFetchResult(it, "LRCLib (Synced)") }
    }
    "LyricsPlus" -> {
        val wbw = if (lyricsMode == 0) {
            safeCall { LyricsPlus.wordByWordLyrics(artist, title, durationSec)?.value }
                ?.takeIf { it.isNotBlank() }
                ?.let { ProviderFetchResult(it, "LyricsPlus (Word-By-Word)") }
        } else null

        wbw ?: safeCall { LyricsPlus.lyrics(artist, title, durationSec)?.value }
            ?.takeIf { it.isNotBlank() }
            ?.let { ProviderFetchResult(it, "LyricsPlus (Synced)") }
    }
    "BetterLyrics" -> {
        val wbw = if (lyricsMode == 0) {
            safeCall { BetterLyrics.wordByWordLyrics(artist, title, durationSec)?.value }
                ?.takeIf { it.isNotBlank() }
                ?.let { ProviderFetchResult(it, "BetterLyrics (Word-By-Word)") }
        } else null

        wbw ?: safeCall { BetterLyrics.lyrics(artist, title, durationSec)?.value }
            ?.takeIf { it.isNotBlank() }
            ?.let { ProviderFetchResult(it, "BetterLyrics (Synced)") }
    }
    "KuGou" -> {
        safeCall { KuGou.lyrics(artist, title, durationSec)?.getOrNull() }
            ?.takeIf { it.lyrics.value.isNotBlank() }
            ?.let { res ->
                ProviderFetchResult(
                    text = res.lyrics.value,
                    providerLabel = res.provider.ifBlank { "KuGou (Line-Level)" }
                )
            }
    }
    else -> null
}

private suspend fun fetchAutoLyrics(
    artist: String,
    title: String,
    durationSec: Long,
    lyricsMode: Int,
    excludedProvider: String? = null
): ProviderFetchResult? = coroutineScope {
    val kugouJob = if (excludedProvider != "KuGou") {
        async(Dispatchers.IO) {
            fetchFromSingleProvider(
                provider = "KuGou",
                artist = artist,
                title = title,
                durationSec = durationSec,
                lyricsMode = lyricsMode
            )
        }
    } else null

    val raceProviders = listOf("LRCLib", "LyricsPlus", "BetterLyrics")
        .filter { it != excludedProvider }

    val remainingJobs = raceProviders.map { provider ->
        async(Dispatchers.IO) {
            fetchFromSingleProvider(
                provider = provider,
                artist = artist,
                title = title,
                durationSec = durationSec,
                lyricsMode = lyricsMode
            )
        }
    }

    if (kugouJob != null) {
        val kugouRes = safeCall {
            withTimeoutOrNull(2500.milliseconds) { kugouJob.await() }
        }?.takeIf { it.text.isNotBlank() }

        if (kugouRes != null) {
            remainingJobs.forEach { it.cancel() }
            return@coroutineScope kugouRes
        }
        kugouJob.cancel()
    }

    if (remainingJobs.isEmpty()) {
        return@coroutineScope null
    }

    val channel = Channel<ProviderFetchResult>(remainingJobs.size)
    val pending = AtomicInteger(remainingJobs.size)
    val forwarders = remainingJobs.map { deferred ->
        launch(Dispatchers.IO) {
            try {
                safeCall { deferred.await() }
                    ?.takeIf { it.text.isNotBlank() }
                    ?.let { channel.trySend(it) }
            } finally {
                if (pending.decrementAndGet() == 0) {
                    channel.close()
                }
            }
        }
    }

    val firstRes = withTimeoutOrNull(2500.milliseconds) { channel.receiveCatching().getOrNull() }
    forwarders.forEach { it.cancel() }
    remainingJobs.forEach { it.cancel() }
    channel.close()

    firstRes
}

@Composable
fun Lyrics(
    mediaId: String,
    isDisplayed: Boolean,
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit,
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
        val [colorPalette, typography] = LocalAppearance.current
        val context = LocalContext.current
        val menuState = LocalMenuState.current
        val currentView = LocalView.current

        val [lyricsMode, onLyricsModeChange] = rememberPreference(lyricsModeKey, 0)
        val [rawLyricsProvider, onLyricsProviderChange] = rememberPreference(lyricsProviderKey, "KuGou")
        val lyricsProvider = remember(rawLyricsProvider) {
            if (rawLyricsProvider.equals("Lyprio", ignoreCase = true)) "LyricsPlus" else rawLyricsProvider
        }

        LaunchedEffect(rawLyricsProvider) {
            if (rawLyricsProvider.equals("Lyprio", ignoreCase = true)) {
                onLyricsProviderChange("LyricsPlus")
            }
        }

        var activeProvider by remember(mediaId) { mutableStateOf(lyricsProvider) }
        var fallbackNotice by remember(mediaId) { mutableStateOf<String?>(null) }
        var lastFetchedProvider by remember(mediaId) { mutableStateOf<String?>(null) }
        var lastFetchedMode by remember(mediaId) { mutableIntStateOf(-1) }
        var isSelectingProvider by remember { mutableStateOf(false) }
        var fetchTrigger by remember(mediaId) { mutableIntStateOf(0) }
        var skipCache by remember(mediaId) { mutableStateOf(false) }

        var lyrics by remember(mediaId) {
            mutableStateOf<Lyrics?>(null)
        }

        val hasSynced = remember(lyrics) { !lyrics?.synced.isNullOrBlank() }
        val hasFixed = remember(lyrics) { !lyrics?.fixed.isNullOrBlank() }

        val effectiveMode = remember(lyricsMode, hasSynced, hasFixed) {
            when (lyricsMode) {
                0 -> if (hasSynced) 0 else 2
                1 -> if (hasSynced) 1 else 2
                else -> 2
            }
        }

        var isEditing by remember(mediaId) {
            mutableStateOf(false)
        }

        var isError by remember(mediaId) {
            mutableStateOf(false)
        }

        val text = remember(lyrics, effectiveMode) {
            when (effectiveMode) {
                0 -> lyrics?.synced?.takeIf { it.isNotBlank() }
                1 -> lyrics?.synced?.takeIf { it.isNotBlank() }
                else -> lyrics?.fixed?.takeIf { it.isNotBlank() }?.cleanSyllableSpacing()
                    ?: lyrics?.synced?.takeIf { it.isNotBlank() }?.toPlainLyrics()
            }
        }

        LaunchedEffect(fallbackNotice) {
            fallbackNotice?.let {
                delay(4.seconds)
                fallbackNotice = null
            }
        }

        LaunchedEffect(mediaId, lyricsMode, lyricsProvider, fetchTrigger) {
            if (mediaId.isBlank()) return@LaunchedEffect

            val bypassCache = skipCache
            skipCache = false

            val needsWordUpgrade = lyricsMode == 0 && lastFetchedMode != 0
            val providerChanged = lastFetchedProvider != null && lastFetchedProvider != lyricsProvider
            val mustFetchNetwork = bypassCache || providerChanged || needsWordUpgrade

            runCatching {
                ensureSongInserted()
                withContext(Dispatchers.IO) {
                    isError = false
                    val isLocal = mediaId.startsWith("content://")
                    val currentLyrics = Database.lyrics(mediaId).firstOrNull()

                    if (isLocal) {
                        val localLyrics = currentLyrics ?: Lyrics(songId = mediaId, fixed = "", synced = null)
                        lyrics = localLyrics
                        activeProvider = "Local"
                        fallbackNotice = null
                        isError = localLyrics.fixed.isNullOrBlank() && localLyrics.synced.isNullOrBlank()
                        return@withContext
                    }

                    if (!mustFetchNetwork && currentLyrics != null &&
                        (!currentLyrics.synced.isNullOrBlank() || !currentLyrics.fixed.isNullOrBlank())
                    ) {
                        lyrics = currentLyrics
                        lastFetchedProvider = lyricsProvider
                        lastFetchedMode = lyricsMode
                        if (currentLyrics.synced.isNullOrBlank() && !currentLyrics.fixed.isNullOrBlank()) {
                            activeProvider = "YouTube"
                        }
                        return@withContext
                    }

                    val mediaMetadata = mediaMetadataProvider()
                    var duration = withContext(Dispatchers.Main) {
                        durationProvider()
                    }

                    var waitAttempts = 0
                    while (duration == C.TIME_UNSET && waitAttempts < 30) {
                        delay(100.milliseconds)
                        waitAttempts++
                        duration = withContext(Dispatchers.Main) {
                            durationProvider()
                        }
                    }

                    val durationSec = if (duration > 0L) duration / 1000L else 0L
                    val artist = mediaMetadata.artist?.toString().orEmpty()
                    val title = mediaMetadata.title?.toString().orEmpty()

                    var activeProv = lyricsProvider
                    var switchNotice: String? = null

                    val fixedResult = if (currentLyrics?.fixed.isNullOrBlank()) {
                        safeCall { Innertube.lyrics(videoId = mediaId)?.getOrNull() }
                            ?.takeIf { it.isNotBlank() }
                            ?: currentLyrics?.fixed
                    } else {
                        currentLyrics.fixed
                    }

                    val syncedResult: String? = if (lyricsProvider == "Auto") {
                        val autoRes = fetchAutoLyrics(artist, title, durationSec, lyricsMode)
                            ?.takeIf { it.text.isNotBlank() }
                        if (autoRes != null) {
                            activeProv = autoRes.providerLabel
                            autoRes.text
                        } else if (!bypassCache) {
                            currentLyrics?.synced?.takeIf { it.isNotBlank() }
                        } else {
                            null
                        }
                    } else {
                        val primaryRes = fetchFromSingleProvider(
                            provider = lyricsProvider,
                            artist = artist,
                            title = title,
                            durationSec = durationSec,
                            lyricsMode = lyricsMode
                        )

                        if (primaryRes != null) {
                            activeProv = primaryRes.providerLabel
                            primaryRes.text
                        } else {
                            val fallbackRes = fetchAutoLyrics(
                                artist = artist,
                                title = title,
                                durationSec = durationSec,
                                lyricsMode = lyricsMode,
                                excludedProvider = lyricsProvider
                            )?.takeIf { it.text.isNotBlank() }

                            if (fallbackRes != null) {
                                activeProv = "${fallbackRes.providerLabel} ($lyricsProvider N/A)"
                                switchNotice = "No lyrics on $lyricsProvider • Switched to ${fallbackRes.providerLabel}"
                                fallbackRes.text
                            } else {
                                null
                            }
                        }
                    }

                    if (syncedResult.isNullOrBlank() && !fixedResult.isNullOrBlank()) {
                        if (lyricsProvider != "Auto") {
                            activeProv = "YouTube ($lyricsProvider N/A)"
                            switchNotice = "No lyrics on $lyricsProvider • Switched to YouTube (Plain Text)"
                        } else {
                            activeProv = "YouTube"
                            switchNotice = "No synced lyrics found • Switched to YouTube (Plain Text)"
                        }
                    } else if (syncedResult.isNullOrBlank() && fixedResult.isNullOrBlank()) {
                        activeProv = "None"
                        switchNotice = null
                    }

                    activeProvider = activeProv
                    fallbackNotice = switchNotice
                    lastFetchedProvider = lyricsProvider
                    lastFetchedMode = lyricsMode

                    val newLyrics = Lyrics(
                        songId = mediaId,
                        fixed = fixedResult.orEmpty(),
                        synced = syncedResult.orEmpty()
                    )

                    lyrics = newLyrics
                    isError = syncedResult.isNullOrBlank() && fixedResult.isNullOrBlank()

                    transaction {
                        runCatching {
                            ensureSongInserted()
                            Database.upsert(newLyrics)
                        }
                    }
                }
            }.exceptionOrNull()?.let {
                if (it is CancellationException) throw it else it.printStackTrace()
            }
        }

        if (isSelectingProvider) {
            ValueSelectorDialog(
                onDismiss = { isSelectingProvider = false },
                title = "Select Lyrics Provider",
                selectedValue = lyricsProvider,
                values = listOf("Auto", "KuGou", "LRCLib", "LyricsPlus", "BetterLyrics"),
                onValueSelected = { newProvider ->
                    isSelectingProvider = false
                    val isSameProvider = newProvider == lyricsProvider
                    lyrics = null
                    isError = false
                    fallbackNotice = null
                    skipCache = true
                    activeProvider = newProvider
                    onLyricsProviderChange(newProvider)
                    if (isSameProvider) {
                        fetchTrigger++
                    }
                }
            )
        }

        if (isEditing) {
            TextFieldDialog(
                hintText = "Lyrics",
                initialTextInput = text.orEmpty(),
                singleLine = false,
                onDismiss = { isEditing = false },
                onDone = { editedText ->
                    val saveAsSynced = if (!hasSynced && !hasFixed) {
                        lyricsMode != 2 || LrcTimestampRegex.containsMatchIn(editedText)
                    } else {
                        effectiveMode != 2
                    }

                    val updatedLyrics = if (saveAsSynced) {
                        Lyrics(
                            songId = mediaId,
                            fixed = lyrics?.fixed.orEmpty(),
                            synced = editedText
                        )
                    } else {
                        Lyrics(
                            songId = mediaId,
                            fixed = editedText,
                            synced = lyrics?.synced.orEmpty()
                        )
                    }

                    lyrics = updatedLyrics
                    fallbackNotice = null
                    isError = updatedLyrics.fixed.isNullOrBlank() && updatedLyrics.synced.isNullOrBlank()
                    if (editedText.isNotBlank()) {
                        activeProvider = "Custom"
                    }

                    transaction {
                        runCatching {
                            ensureSongInserted()
                            Database.upsert(updatedLyrics)
                        }
                    }
                }
            )
        }

        if (effectiveMode != 2) {
            DisposableEffect(Unit) {
                currentView.keepScreenOn = true
                onDispose {
                    currentView.keepScreenOn = false
                }
            }
        }

        var isOverlayVisible by remember(mediaId, effectiveMode, activeProvider, text) {
            mutableStateOf(true)
        }

        LaunchedEffect(mediaId, effectiveMode, activeProvider, text) {
            if (!text.isNullOrBlank() && !isError) {
                isOverlayVisible = true
                delay(2000L)
                isOverlayVisible = false
            } else {
                isOverlayVisible = false
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp)
            ) {
                AnimatedVisibility(
                    visible = isOverlayVisible && !text.isNullOrBlank() && !isError,
                    enter = slideInVertically(animationSpec = tween(400)) { -it } + fadeIn(animationSpec = tween(400)),
                    exit = slideOutVertically(animationSpec = tween(400)) { -it } + fadeOut(animationSpec = tween(400))
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        val modeLabel = when (effectiveMode) {
                            0 -> "Word-By-Word"
                            1 -> "Line-By-Line"
                            else -> "Plain Text"
                        }
                        BasicText(
                            text = "Mode: $modeLabel | Provider: $activeProvider",
                            style = typography.xxs.center.medium.color(Color.White.copy(alpha = 0.7f))
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isOverlayVisible && fallbackNotice != null && !isError,
                    enter = slideInVertically(animationSpec = tween(400)) { -it } + fadeIn(animationSpec = tween(400)),
                    exit = slideOutVertically(animationSpec = tween(400)) { -it } + fadeOut(animationSpec = tween(400))
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xCC3A2800))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        BasicText(
                            text = fallbackNotice.orEmpty(),
                            style = typography.xxs.center.medium.color(Color(0xFFFFD54F))
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isError,
                enter = slideInVertically { -it },
                exit = slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
            ) {
                val errorText = if (lyricsProvider == "Auto") {
                    "Lyrics are not available for this song"
                } else {
                    "No lyrics found on $lyricsProvider or any fallback provider"
                }
                BasicText(
                    text = errorText,
                    style = typography.xs.center.medium.color(PureBlackColorPalette.text),
                    modifier = Modifier
                        .background(Color.Black.copy(0.4f))
                        .padding(all = 8.dp)
                        .fillMaxWidth()
                )
            }

            AnimatedContent(
                targetState = effectiveMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "lyricsMode"
            ) { mode ->
                when (mode) {
                    0 -> {
                        if (!text.isNullOrBlank()) {
                            LyricsWordByWord(
                                text = text,
                                size = size
                            )
                        }
                    }
                    1 -> {
                        val density = LocalDensity.current
                        val player = LocalPlayerServiceBinder.current?.player
                            ?: return@AnimatedContent

                        val synchronizedLyrics = remember(text) {
                            text?.takeIf { it.isNotBlank() }?.let { t ->
                                SynchronizedLyrics(t.cleanSyllableSpacing()) {
                                    // Compensate for audio buffer latency + transition animation startup
                                    player.currentPosition + 120L
                                }
                            }
                        }

                        if (synchronizedLyrics != null) {
                            val firstLyricTime = remember(synchronizedLyrics) {
                                synchronizedLyrics.sentences.firstOrNull { it.text.isNotBlank() || it.words.isNotEmpty() }?.timestamp
                                    ?: synchronizedLyrics.sentences.firstOrNull()?.timestamp
                                    ?: 0L
                            }

                            var currentPos by remember(synchronizedLyrics) { mutableLongStateOf(player.currentPosition) }
                            var currentLineIndex by remember(synchronizedLyrics) { mutableIntStateOf(synchronizedLyrics.index) }

                            val isBeforeLyricsStart = firstLyricTime > 0L && currentPos < firstLyricTime
                            val startProgress = if (firstLyricTime > 0L) {
                                (currentPos.toFloat() / firstLyricTime.toFloat()).coerceIn(0f, 1f)
                            } else 1f

                            val lazyListState = rememberLazyListState(
                                currentLineIndex.coerceAtLeast(0),
                                with(density) { size.roundToPx() } / 6
                            )

                            LaunchedEffect(synchronizedLyrics) {
                                val center = with(density) { size.roundToPx() } / 6

                                while (isActive) {
                                    withFrameNanos {
                                        currentPos = player.currentPosition
                                    }
                                    if (synchronizedLyrics.update()) {
                                        currentLineIndex = synchronizedLyrics.index
                                        if (currentLineIndex >= 0) {
                                            lazyListState.animateScrollToItem(
                                                currentLineIndex,
                                                center
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                contentAlignment = Alignment.TopStart,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                LazyColumn(
                                    state = lazyListState,
                                    userScrollEnabled = false,
                                    contentPadding = PaddingValues(vertical = size / 2),
                                    horizontalAlignment = Alignment.Start,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalFadingEdge()
                                ) {
                                    itemsIndexed(
                                        items = synchronizedLyrics.sentences,
                                        key = { index, sentence -> "${index}_${sentence.timestamp}" }
                                    ) { index, sentence ->
                                        val isActiveLine = index == currentLineIndex
                                        val cleanLineText = remember(sentence.text) {
                                            sentence.text.cleanSyllableSpacing()
                                        }

                                        val color by animateColorAsState(
                                            targetValue = if (isActiveLine) colorPalette.text else colorPalette.textDisabled,
                                            animationSpec = tween(durationMillis = 200),
                                            label = "lineColor"
                                        )
                                        val lineScale by animateFloatAsState(
                                            targetValue = if (isActiveLine) 1.02f else 0.98f,
                                            animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
                                            label = "lineScale"
                                        )
                                        val lineAlpha by animateFloatAsState(
                                            targetValue = if (isActiveLine) 1.0f else 0.5f,
                                            animationSpec = tween(durationMillis = 200),
                                            label = "lineAlpha"
                                        )

                                        if (cleanLineText.isBlank()) {
                                            Image(
                                                painter = painterResource(R.drawable.musical_notes),
                                                contentDescription = null,
                                                colorFilter = ColorFilter.tint(color),
                                                modifier = Modifier
                                                    .padding(vertical = 12.dp, horizontal = 24.dp)
                                                    .size(28.dp)
                                                    .graphicsLayer {
                                                        scaleX = lineScale
                                                        scaleY = lineScale
                                                        alpha = lineAlpha
                                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                                    }
                                            )
                                        } else {
                                            BasicText(
                                                text = cleanLineText,
                                                style = typography.xs.copy(fontSize = 25.sp, lineHeight = 35.sp).bold.color(color),
                                                modifier = Modifier
                                                    .padding(vertical = 12.dp, horizontal = 24.dp)
                                                    .fillMaxWidth()
                                                    .graphicsLayer {
                                                        scaleX = lineScale
                                                        scaleY = lineScale
                                                        alpha = lineAlpha
                                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                                    }
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = isBeforeLyricsStart,
                                    enter = fadeIn(tween(200)),
                                    exit = fadeOut(tween(300)),
                                    modifier = Modifier
                                        .padding(top = 48.dp)
                                        .align(Alignment.TopCenter)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.6f)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(colorPalette.textDisabled.copy(alpha = 0.3f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(startProgress)
                                                .clip(CircleShape)
                                                .background(colorPalette.text)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (!text.isNullOrEmpty()) {
                            val scrollState = rememberScrollState()
                            BasicText(
                                text = text,
                                style = typography.xs.center.medium.color(colorPalette.text),
                                modifier = Modifier
                                    .verticalFadingEdge()
                                    .verticalScroll(scrollState)
                                    .fillMaxWidth()
                                    .padding(vertical = size / 4, horizontal = 32.dp)
                            )
                        }
                    }
                }
            }

            if (text.isNullOrBlank() && !isError) {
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
                colorFilter = ColorFilter.tint(colorPalette.text),
                modifier = Modifier
                    .padding(all = 4.dp)
                    .animatedClickable(
                        indication = androidx.compose.material3.ripple(bounded = false),
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            menuState.display {
                                Menu {
                                    val modeName = when (lyricsMode) {
                                        0 -> "Word-By-Word"
                                        1 -> "Line-By-Line"
                                        else -> "Plain Text"
                                    }
                                    MenuEntry(
                                        icon = R.drawable.time,
                                        text = "Lyrics Mode: $modeName",
                                        secondaryText = "Active: $activeProvider | Tap to cycle: Word-By-Word -> Line-By-Line -> Plain Text",
                                        onClick = {
                                            menuState.hide()
                                            onLyricsModeChange((lyricsMode + 1) % 3)
                                        }
                                    )

                                    MenuEntry(
                                        icon = R.drawable.search,
                                        text = "Provider: $lyricsProvider",
                                        secondaryText = "Active: $activeProvider | Tap to choose provider",
                                        onClick = {
                                            menuState.hide()
                                            isSelectingProvider = true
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
                                            val query = "${mediaMetadata.title} ${mediaMetadata.artist} lyrics"

                                            try {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_WEB_SEARCH).apply {
                                                        putExtra(SearchManager.QUERY, query)
                                                    }
                                                )
                                            } catch (_: ActivityNotFoundException) {
                                                try {
                                                    context.startActivity(
                                                        Intent(
                                                            Intent.ACTION_VIEW,
                                                            "https://www.google.com/search?q=${Uri.encode(query)}".toUri()
                                                        )
                                                    )
                                                } catch (_: ActivityNotFoundException) {
                                                    context.toast("Couldn't find an application to browse the Internet")
                                                }
                                            }
                                        }
                                    )

                                    MenuEntry(
                                        icon = R.drawable.download,
                                        text = "Fetch lyrics again",
                                        enabled = lyrics != null || isError,
                                        onClick = {
                                            menuState.hide()
                                            val clearedLyrics = if (effectiveMode != 2) {
                                                Lyrics(
                                                    songId = mediaId,
                                                    fixed = lyrics?.fixed.orEmpty(),
                                                    synced = ""
                                                )
                                            } else {
                                                Lyrics(
                                                    songId = mediaId,
                                                    fixed = "",
                                                    synced = lyrics?.synced.orEmpty()
                                                )
                                            }

                                            lyrics = null
                                            isError = false
                                            fallbackNotice = null
                                            skipCache = true

                                            transaction {
                                                runCatching {
                                                    ensureSongInserted()
                                                    Database.upsert(clearedLyrics)
                                                }
                                            }

                                            fetchTrigger++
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