package com.nanerbs25.vimusicrevamped.ui.screens.player

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import com.nanerbs25.vimusicrevamped.LocalPlayerServiceBinder
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.verticalFadingEdge
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val SYNC_LEAD_MS = 90L
private const val WORD_JOINER = '\u2060'
private const val VOWELS = "aeiouyAEIOUYáéíóúàèìòùâêîôûäëïöüãõñÁÉÍÓÚÀÈÌÒÙÂÊÎÔÛÄËÏÖÜÃÕÑ"
private val WhitespaceRegex = Regex("""\s+""")
private val LineTimestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
private val InlineSyllableRegex = Regex("""<(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?>([^<]*)""")

private data class RawToken(
    val timestamp: Long,
    val text: String,
    var continuesWord: Boolean,
    val hasExplicitJoiner: Boolean = false,
    var explicitEndTimestamp: Long? = null
)

private data class SyllableItem(
    val text: String,
    val startTimestamp: Long,
    val endTimestamp: Long
)

private data class WordGroup(
    val syllables: List<SyllableItem>
)

private data class ParsedLyricSentence(
    val timestamp: Long,
    val explicitEndTimestamp: Long?,
    val isInstrumental: Boolean,
    val rawTokens: List<RawToken>,
    val plainFallbackText: String
)

private fun parseTimestampTagMs(minStr: String, secStr: String, fracStr: String): Long {
    val min = minStr.toLongOrNull() ?: 0L
    val sec = secStr.toLongOrNull() ?: 0L
    val ms = when (fracStr.length) {
        0 -> 0L
        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
        else -> fracStr.take(3).toLongOrNull() ?: 0L
    }
    return min * 60_000L + sec * 1_000L + ms
}

private fun parseWordByWordSentences(rawLrc: String): List<ParsedLyricSentence> {
    val result = mutableListOf<ParsedLyricSentence>()

    for (rawLine in rawLrc.lines()) {
        val trimmedLine = rawLine.trim()
        if (trimmedLine.isEmpty()) continue

        val lineMatches = LineTimestampRegex.findAll(trimmedLine).toList()
        if (lineMatches.isEmpty()) continue
        if (lineMatches.size == 1 && lineMatches.first().range.first > 0) continue

        val contentStart = lineMatches.last().range.last + 1
        val body = trimmedLine.substring(contentStart)

        val baseTokens = mutableListOf<RawToken>()
        var trailingSentenceEnd: Long? = null

        for (match in InlineSyllableRegex.findAll(body)) {
            val ts = parseTimestampTagMs(
                match.groupValues[1],
                match.groupValues[2],
                match.groupValues[3]
            )
            val chunk = match.groupValues[4]
            val startsWithWhitespace = chunk.isNotEmpty() && chunk.first().isWhitespace()
            val endsWithWhitespace = chunk.isNotEmpty() && chunk.last().isWhitespace()
            val strippedChunk = chunk.trim()

            // Empty or whitespace-only tag acts as a vocal cutoff / word-boundary timestamp
            if (strippedChunk.isEmpty()) {
                baseTokens.lastOrNull()?.let { prev ->
                    val prevEnd = prev.explicitEndTimestamp
                    if (prevEnd == null || ts > prevEnd) {
                        prev.explicitEndTimestamp = ts
                    }
                    if (chunk.isNotEmpty() && !prev.hasExplicitJoiner) {
                        prev.continuesWord = false
                    }
                }
                trailingSentenceEnd = ts
                continue
            }

            if (startsWithWhitespace) {
                baseTokens.lastOrNull()?.let { prev ->
                    if (!prev.hasExplicitJoiner) {
                        prev.continuesWord = false
                    }
                    if (prev.explicitEndTimestamp == null) {
                        prev.explicitEndTimestamp = ts
                    }
                }
            }

            val hasJoiner = strippedChunk.endsWith(WORD_JOINER)
            val cleanText = if (hasJoiner) {
                strippedChunk.dropLast(1).replace(WORD_JOINER.toString(), "")
            } else {
                strippedChunk.replace(WORD_JOINER.toString(), "")
            }
            val continuesWord = hasJoiner || !endsWithWhitespace

            if (cleanText.isNotEmpty()) {
                baseTokens.add(
                    RawToken(
                        timestamp = ts,
                        text = cleanText,
                        continuesWord = continuesWord,
                        hasExplicitJoiner = hasJoiner
                    )
                )
            }
        }

        baseTokens.lastOrNull()?.let { last ->
            last.continuesWord = false
            val endTs = trailingSentenceEnd
            if (endTs != null && endTs > last.timestamp) {
                last.explicitEndTimestamp = endTs
            }
        }

        val cleanPlain = body.replace(InlineSyllableRegex, "$4")
            .replace("\u2060 ", "")
            .replace(WORD_JOINER.toString(), "")
            .trim()

        val firstLineTs = parseTimestampTagMs(
            lineMatches.first().groupValues[1],
            lineMatches.first().groupValues[2],
            lineMatches.first().groupValues[3]
        )

        for (tagMatch in lineMatches) {
            val lineTs = parseTimestampTagMs(
                tagMatch.groupValues[1],
                tagMatch.groupValues[2],
                tagMatch.groupValues[3]
            )
            // Shift inline tags when a chorus line has multiple [mm:ss.xx] timestamps
            val delta = lineTs - firstLineTs
            val shiftedTokens = if (delta == 0L) {
                baseTokens.map { it.copy() }
            } else {
                baseTokens.map { tok ->
                    tok.copy(
                        timestamp = (tok.timestamp + delta).coerceAtLeast(0L),
                        explicitEndTimestamp = tok.explicitEndTimestamp?.let { (it + delta).coerceAtLeast(0L) }
                    )
                }
            }
            val shiftedEnd = trailingSentenceEnd?.let { (it + delta).coerceAtLeast(0L) }

            result.add(
                ParsedLyricSentence(
                    timestamp = lineTs,
                    explicitEndTimestamp = shiftedEnd,
                    isInstrumental = shiftedTokens.isEmpty() && cleanPlain.isBlank(),
                    rawTokens = shiftedTokens,
                    plainFallbackText = cleanPlain
                )
            )
        }
    }

    return result.sortedBy { it.timestamp }
}

private fun estimateVocalWeight(word: String): Float {
    var weight = 0.6f + (word.length * 0.35f)
    for (ch in word) {
        if (ch in VOWELS) weight += 0.45f
    }
    return weight.coerceAtLeast(1f)
}

private fun buildWordGroupsForSentence(
    sentence: ParsedLyricSentence,
    nextSentenceTimestamp: Long?
): List<WordGroup> {
    if (sentence.isInstrumental) return emptyList()

    val effectiveLineEnd = sentence.explicitEndTimestamp
        ?.takeIf { it > sentence.timestamp }
        ?: nextSentenceTimestamp?.takeIf { it > sentence.timestamp }

    val tokens = sentence.rawTokens.ifEmpty {
        val splitWords = sentence.plainFallbackText
            .split(WhitespaceRegex)
            .filter { it.isNotBlank() }

        if (splitWords.isEmpty()) {
            emptyList()
        } else {
            val weights = splitWords.map(::estimateVocalWeight)
            val totalWeight = weights.sum().coerceAtLeast(1f)
            val naturalDuration = (totalWeight * 165L).toLong().coerceIn(500L, 6500L)
            val lineSpan = if (effectiveLineEnd != null) {
                (effectiveLineEnd - sentence.timestamp).coerceIn(350L, naturalDuration.coerceAtLeast(1800L))
            } else {
                naturalDuration
            }

            var cursor = sentence.timestamp
            splitWords.mapIndexed { idx, word ->
                val slice = ((weights[idx] / totalWeight) * lineSpan).toLong().coerceAtLeast(70L)
                val endTs = if (idx == splitWords.lastIndex) {
                    sentence.timestamp + lineSpan
                } else {
                    cursor + slice
                }
                RawToken(
                    timestamp = cursor,
                    text = word,
                    continuesWord = false,
                    explicitEndTimestamp = endTs
                ).also { cursor = endTs }
            }
        }
    }

    val groups = mutableListOf<WordGroup>()
    var currentGroup = mutableListOf<SyllableItem>()

    for (tokenIdx in tokens.indices) {
        val token = tokens[tokenIdx]
        val isLastToken = tokenIdx == tokens.lastIndex
        val continuesWord = token.continuesWord && !isLastToken

        val nextTokenStart = tokens.getOrNull(tokenIdx + 1)?.timestamp
        val explicitEnd = token.explicitEndTimestamp
        val rawEnd = when {
            explicitEnd != null && explicitEnd > token.timestamp -> {
                if (nextTokenStart != null && nextTokenStart > token.timestamp) {
                    minOf(explicitEnd, nextTokenStart)
                } else {
                    explicitEnd
                }
            }
            nextTokenStart != null && nextTokenStart > token.timestamp -> nextTokenStart
            isLastToken && effectiveLineEnd != null && effectiveLineEnd > token.timestamp -> {
                val maxTail = (token.text.length * 140L).coerceIn(450L, 2200L)
                minOf(effectiveLineEnd, token.timestamp + maxTail)
            }
            else -> {
                val fallbackDur = (token.text.length * 110L).coerceIn(220L, 1200L)
                token.timestamp + fallbackDur
            }
        }

        val endTimestamp = maxOf(rawEnd, token.timestamp + 35L)

        currentGroup.add(
            SyllableItem(
                text = token.text,
                startTimestamp = token.timestamp,
                endTimestamp = endTimestamp
            )
        )

        if (!continuesWord) {
            groups.add(WordGroup(currentGroup))
            currentGroup = mutableListOf()
        }
    }

    if (currentGroup.isNotEmpty()) {
        groups.add(WordGroup(currentGroup))
    }

    return groups
}

private fun findActiveSentenceIndex(sentences: List<ParsedLyricSentence>, positionMs: Long): Int {
    if (sentences.isEmpty()) return -1
    var low = 0
    var high = sentences.lastIndex
    var activeIdx = -1

    while (low <= high) {
        val mid = (low + high) ushr 1
        if (sentences[mid].timestamp <= positionMs) {
            activeIdx = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return activeIdx
}

@Composable
private fun rememberSmoothPlaybackPosition(player: Player): LongState {
    val positionState = remember(player) {
        mutableLongStateOf(player.currentPosition.coerceAtLeast(0L))
    }

    LaunchedEffect(player) {
        var isPlaying = player.isPlaying
        var playbackSpeed = player.playbackParameters.speed.coerceAtLeast(0.1f)
        val initialPos = player.currentPosition.coerceAtLeast(0L)

        var anchorPositionMs = initialPos
        var anchorElapsedMs = SystemClock.elapsedRealtime()
        var lastRawPlayerPos = initialPos
        var emittedPosMs = initialPos
        positionState.longValue = initialPos

        fun hardResetClock(newPosMs: Long) {
            val safePos = newPosMs.coerceAtLeast(0L)
            anchorPositionMs = safePos
            anchorElapsedMs = SystemClock.elapsedRealtime()
            lastRawPlayerPos = safePos
            emittedPosMs = safePos
            positionState.longValue = safePos
        }

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                val actual = player.currentPosition.coerceAtLeast(0L)
                val syncedPos = if (playing) maxOf(emittedPosMs, actual) else actual
                anchorPositionMs = syncedPos
                anchorElapsedMs = SystemClock.elapsedRealtime()
                lastRawPlayerPos = actual
                emittedPosMs = syncedPos
                positionState.longValue = syncedPos
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                hardResetClock(newPosition.positionMs)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                hardResetClock(player.currentPosition)
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                val now = SystemClock.elapsedRealtime()
                val currentPredicted = if (isPlaying) {
                    anchorPositionMs + ((now - anchorElapsedMs) * playbackSpeed).toLong()
                } else {
                    emittedPosMs
                }
                anchorPositionMs = maxOf(emittedPosMs, currentPredicted)
                anchorElapsedMs = now
                playbackSpeed = playbackParameters.speed.coerceAtLeast(0.1f)
            }
        }

        player.addListener(listener)
        try {
            while (isActive) {
                withFrameNanos {
                    val actualPos = player.currentPosition.coerceAtLeast(0L)
                    val nowElapsed = SystemClock.elapsedRealtime()

                    if (isPlaying) {
                        // Only re-anchor when ExoPlayer actually publishes a new position tick;
                        // ignore stale repeated reads so the clock never snaps backwards.
                        if (actualPos != lastRawPlayerPos) {
                            lastRawPlayerPos = actualPos
                            val predictedNow = anchorPositionMs +
                                    ((nowElapsed - anchorElapsedMs) * playbackSpeed).toLong()
                            val drift = actualPos - predictedNow

                            if (abs(drift) > 150L) {
                                anchorPositionMs = actualPos
                                anchorElapsedMs = nowElapsed
                                if (actualPos > emittedPosMs) {
                                    emittedPosMs = actualPos
                                }
                            } else {
                                // Catch up faster when behind the song; smooth gently when ahead
                                val gain = if (drift > 0L) 0.65 else 0.25
                                anchorPositionMs = predictedNow + (drift * gain).toLong()
                                anchorElapsedMs = nowElapsed
                            }
                        }

                        val predictedPos = anchorPositionMs +
                                ((nowElapsed - anchorElapsedMs) * playbackSpeed).toLong()
                        val monotonicPos = maxOf(emittedPosMs, predictedPos)
                        emittedPosMs = monotonicPos
                        positionState.longValue = monotonicPos
                    } else {
                        lastRawPlayerPos = actualPos
                        anchorPositionMs = actualPos
                        anchorElapsedMs = nowElapsed
                        emittedPosMs = actualPos
                        positionState.longValue = actualPos
                    }
                }
            }
        } finally {
            player.removeListener(listener)
        }
    }

    return positionState
}

@Composable
fun LyricsWordByWord(
    text: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val [colorPalette, typography] = LocalAppearance.current
    val density = LocalDensity.current
    val player = LocalPlayerServiceBinder.current?.player ?: return

    val sentences = remember(text) { parseWordByWordSentences(text) }
    val sentenceWordGroups = remember(sentences) {
        sentences.mapIndexed { index, sentence ->
            buildWordGroupsForSentence(
                sentence = sentence,
                nextSentenceTimestamp = sentences.getOrNull(index + 1)?.timestamp
            )
        }
    }

    val firstLyricTime = remember(sentences) {
        sentences.firstOrNull { !it.isInstrumental }?.timestamp
            ?: sentences.firstOrNull()?.timestamp
            ?: 0L
    }

    val positionState = rememberSmoothPlaybackPosition(player)

    var currentLineIndex by remember(sentences) {
        mutableIntStateOf(
            findActiveSentenceIndex(
                sentences,
                player.currentPosition.coerceAtLeast(0L) + SYNC_LEAD_MS
            )
        )
    }
    var isBeforeLyricsStart by remember(sentences, firstLyricTime) {
        mutableIntStateOf(if (firstLyricTime > 0L && player.currentPosition < firstLyricTime) 1 else 0)
    }

    val lazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = currentLineIndex.coerceAtLeast(0),
        initialFirstVisibleItemScrollOffset = with(density) { size.roundToPx() } / 6
    )

    val inactiveWordStyle = remember(typography, colorPalette) {
        typography.xs.copy(fontSize = 25.sp, lineHeight = 35.sp).bold.color(colorPalette.textDisabled)
    }
    val activeWordStyle = remember(typography, colorPalette) {
        typography.xs.copy(fontSize = 25.sp, lineHeight = 35.sp).bold.color(colorPalette.text)
    }

    LaunchedEffect(sentences, firstLyricTime, positionState) {
        val centerOffsetPx = with(density) { size.roundToPx() } / 6
        var scrollJob: Job? = null

        snapshotFlow<Long> { positionState.longValue }
            .collect { pos ->
                val beforeStart = if (firstLyricTime > 0L && pos < firstLyricTime) 1 else 0
                if (beforeStart != isBeforeLyricsStart) {
                    isBeforeLyricsStart = beforeStart
                }

                val nextIdx = findActiveSentenceIndex(sentences, pos + SYNC_LEAD_MS)
                if (nextIdx != currentLineIndex) {
                    currentLineIndex = nextIdx
                    if (nextIdx >= 0) {
                        scrollJob?.cancel()
                        scrollJob = launch {
                            lazyListState.animateScrollToItem(
                                index = nextIdx,
                                scrollOffset = centerOffsetPx
                            )
                        }
                    }
                }
            }
    }

    Box(
        contentAlignment = Alignment.TopStart,
        modifier = modifier.fillMaxSize()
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
                items = sentences,
                key = { index, sentence -> "${index}_${sentence.timestamp}" }
            ) { index, sentence ->
                val isActiveLine = index == currentLineIndex
                val wordGroups = sentenceWordGroups[index]

                val noteColor by animateColorAsState(
                    targetValue = if (isActiveLine) colorPalette.text else colorPalette.textDisabled,
                    animationSpec = tween(durationMillis = 200),
                    label = "sentenceColor"
                )
                val lineScale by animateFloatAsState(
                    targetValue = if (isActiveLine) 1.02f else 0.98f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
                    label = "sentenceScale"
                )
                val lineAlpha by animateFloatAsState(
                    targetValue = if (isActiveLine) 1.0f else 0.5f,
                    animationSpec = tween(durationMillis = 200),
                    label = "sentenceAlpha"
                )

                if (sentence.isInstrumental) {
                    Image(
                        painter = painterResource(R.drawable.musical_notes),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(noteColor),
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
                    FlowRow(
                        horizontalArrangement = Arrangement.Start,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .padding(vertical = 12.dp, horizontal = 24.dp)
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = lineScale
                                scaleY = lineScale
                                alpha = lineAlpha
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                    ) {
                        for (groupIdx in wordGroups.indices) {
                            val group = wordGroups[groupIdx]
                            val isLastWordInLine = groupIdx == wordGroups.lastIndex

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.wrapContentWidth()
                            ) {
                                for (syl in group.syllables) {
                                    Box(modifier = Modifier.wrapContentWidth()) {
                                        BasicText(
                                            text = syl.text,
                                            maxLines = 1,
                                            softWrap = false,
                                            style = inactiveWordStyle
                                        )
                                        BasicText(
                                            text = syl.text,
                                            maxLines = 1,
                                            softWrap = false,
                                            style = activeWordStyle,
                                            modifier = Modifier.drawWithContent {
                                                val pos = positionState.longValue + SYNC_LEAD_MS
                                                val progress = when {
                                                    index < currentLineIndex -> 1f
                                                    index > currentLineIndex + 1 -> 0f
                                                    pos >= syl.endTimestamp -> 1f
                                                    pos <= syl.startTimestamp -> 0f
                                                    else -> {
                                                        val span = (syl.endTimestamp - syl.startTimestamp)
                                                            .coerceAtLeast(1L)
                                                        ((pos - syl.startTimestamp).toFloat() / span.toFloat())
                                                            .coerceIn(0f, 1f)
                                                    }
                                                }

                                                if (progress >= 0.999f) {
                                                    drawContent()
                                                } else if (progress > 0.001f) {
                                                    val clipWidth = this.size.width * progress
                                                    clipRect(right = clipWidth) {
                                                        this@drawWithContent.drawContent()
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }

                                if (!isLastWordInLine) {
                                    Spacer(modifier = Modifier.width(7.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isBeforeLyricsStart == 1,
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
                    .drawBehind {
                        if (firstLyricTime > 0L) {
                            val progress = (positionState.longValue.toFloat() / firstLyricTime.toFloat())
                                .coerceIn(0f, 1f)
                            if (progress > 0f) {
                                val canvasSize = this.size
                                drawRect(
                                    color = colorPalette.text,
                                    size = canvasSize.copy(width = canvasSize.width * progress)
                                )
                            }
                        }
                    }
            )
        }
    }
}