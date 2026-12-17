package com.nanerbs25.vimusicrevamped.ui.screens.player

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.ui.components.themed.TextPlaceholder
import com.nanerbs25.vimusicrevamped.ui.components.themed.animatedClickable
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.valentinilk.shimmer.shimmer
import com.nanerbs25.vimusicrevamped.utils.bold
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.secondary
import com.nanerbs25.vimusicrevamped.utils.semiBold
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.commentsPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class RepliesState(
    val isExpanded: Boolean = false,
    val isLoading: Boolean = false,
    val items: List<Innertube.Comment> = emptyList(),
    val continuation: String? = null,
    val error: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    videoId: String,
    songTitle: String?,
    summary: Innertube.CommentsSummary,
    onDismiss: () -> Unit
) {
    val (colorPalette, typography) = LocalAppearance.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val sortOptions = summary.sortOptions
    var selectedSortIndex by remember(videoId) {
        mutableIntStateOf(sortOptions.indexOfFirst { it.selected }.coerceAtLeast(0))
    }

    val initialToken = remember(videoId, selectedSortIndex, summary) {
        sortOptions.getOrNull(selectedSortIndex)?.continuation ?: summary.continuation
    }

    var comments by remember(videoId, selectedSortIndex) {
        mutableStateOf<List<Innertube.Comment>>(emptyList())
    }
    var nextContinuation by remember(videoId, selectedSortIndex) {
        mutableStateOf<String?>(null)
    }
    var isLoadingInitial by remember(videoId, selectedSortIndex) {
        mutableStateOf(true)
    }
    var isLoadingMore by remember(videoId, selectedSortIndex) {
        mutableStateOf(false)
    }
    var hasError by remember(videoId, selectedSortIndex) {
        mutableStateOf(false)
    }
    var retryTrigger by remember(videoId, selectedSortIndex) {
        mutableIntStateOf(0)
    }

    val repliesStates = remember(videoId, selectedSortIndex) {
        mutableStateMapOf<String, RepliesState>()
    }

    LaunchedEffect(videoId, selectedSortIndex, initialToken, retryTrigger) {
        val token = initialToken
        if (token.isNullOrBlank()) {
            isLoadingInitial = false
            hasError = true
            return@LaunchedEffect
        }
        isLoadingInitial = true
        hasError = false
        val page = withContext(Dispatchers.IO) {
            Innertube.commentsPage(token)?.getOrNull()
        }
        if (page == null) {
            hasError = true
        } else {
            comments = page.comments
            nextContinuation = page.continuation
        }
        isLoadingInitial = false
    }

    fun loadMore() {
        val token = nextContinuation
        if (token.isNullOrBlank() || isLoadingMore || isLoadingInitial) return
        isLoadingMore = true
        scope.launch {
            val page = withContext(Dispatchers.IO) {
                Innertube.commentsPage(token)?.getOrNull()
            }
            if (page != null) {
                val existingIds = comments.map { it.id }.toHashSet()
                val appended = page.comments.filter { existingIds.add(it.id) }
                comments = comments + appended
                nextContinuation = page.continuation
            }
            isLoadingMore = false
        }
    }

    fun toggleReplies(comment: Innertube.Comment) {
        val current = repliesStates[comment.id]
        if (current != null && current.items.isNotEmpty()) {
            repliesStates[comment.id] = current.copy(isExpanded = !current.isExpanded)
            return
        }
        val token = comment.repliesContinuation ?: return
        repliesStates[comment.id] = RepliesState(isExpanded = true, isLoading = true)
        scope.launch {
            val page = withContext(Dispatchers.IO) {
                Innertube.commentsPage(token)?.getOrNull()
            }
            if (page != null) {
                repliesStates[comment.id] = RepliesState(
                    isExpanded = true,
                    isLoading = false,
                    items = page.comments,
                    continuation = page.continuation
                )
            } else {
                repliesStates[comment.id] = RepliesState(
                    isExpanded = true,
                    isLoading = false,
                    error = true
                )
            }
        }
    }

    fun loadMoreReplies(comment: Innertube.Comment) {
        val current = repliesStates[comment.id] ?: return
        val token = current.continuation ?: return
        if (current.isLoading) return
        repliesStates[comment.id] = current.copy(isLoading = true, error = false)
        scope.launch {
            val page = withContext(Dispatchers.IO) {
                Innertube.commentsPage(token)?.getOrNull()
            }
            if (page != null) {
                val existingIds = current.items.map { it.id }.toHashSet()
                val appended = page.comments.filter { existingIds.add(it.id) }
                repliesStates[comment.id] = current.copy(
                    isLoading = false,
                    items = current.items + appended,
                    continuation = page.continuation
                )
            } else {
                repliesStates[comment.id] = current.copy(isLoading = false, error = true)
            }
        }
    }

    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMore, nextContinuation, isLoadingMore, isLoadingInitial) {
        if (shouldLoadMore && nextContinuation != null && !isLoadingMore && !isLoadingInitial) {
            loadMore()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorPalette.background1,
        contentColor = colorPalette.text,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
        ) {
            // Drag pill
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colorPalette.textDisabled.copy(alpha = 0.45f))
            )

            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText(
                            text = "Comments",
                            style = typography.m.bold.color(colorPalette.text)
                        )
                        summary.commentCountText?.let { countText ->
                            Surface(
                                shape = CircleShape,
                                color = colorPalette.background2
                            ) {
                                BasicText(
                                    text = countText,
                                    style = typography.xxs.semiBold.color(colorPalette.textSecondary),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    songTitle?.takeIf { it.isNotBlank() }?.let { title ->
                        BasicText(
                            text = title,
                            style = typography.xxs.medium.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colorPalette.background2)
                        .animatedClickable(onClick = onDismiss)
                ) {
                    Image(
                        painter = painterResource(R.drawable.close),
                        contentDescription = "Close comments",
                        colorFilter = ColorFilter.tint(colorPalette.text),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (sortOptions.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    sortOptions.forEachIndexed { index, option ->
                        val selected = index == selectedSortIndex
                        FilterChip(
                            selected = selected,
                            onClick = { selectedSortIndex = index },
                            shape = CircleShape,
                            label = {
                                Text(
                                    text = option.title,
                                    style = typography.xxs.semiBold.color(
                                        if (selected) colorPalette.onAccent else colorPalette.text
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorPalette.accent,
                                selectedLabelColor = colorPalette.onAccent,
                                containerColor = colorPalette.background2,
                                labelColor = colorPalette.text
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) colorPalette.accent else colorPalette.textDisabled.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.height(30.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                color = colorPalette.textDisabled.copy(alpha = 0.14f),
                modifier = Modifier.padding(top = 6.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    isLoadingInitial -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .shimmer()
                        ) {
                            repeat(6) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(colorPalette.textDisabled.copy(alpha = 0.25f))
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        TextPlaceholder(modifier = Modifier.fillMaxWidth(0.42f))
                                        TextPlaceholder(modifier = Modifier.fillMaxWidth(0.92f))
                                        TextPlaceholder(modifier = Modifier.fillMaxWidth(0.7f))
                                    }
                                }
                            }
                        }
                    }

                    hasError && comments.isEmpty() -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                        ) {
                            BasicText(
                                text = "Couldn't load comments",
                                style = typography.s.semiBold.color(colorPalette.text)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = { retryTrigger++ },
                                colors = ButtonDefaults.textButtonColors(contentColor = colorPalette.accent)
                            ) {
                                Text("Retry")
                            }
                        }
                    }

                    comments.isEmpty() -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                        ) {
                            BasicText(
                                text = "No comments yet",
                                style = typography.s.medium.secondary
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = comments,
                                key = { it.id }
                            ) { comment ->
                                CommentItemCard(
                                    comment = comment,
                                    repliesState = repliesStates[comment.id],
                                    onToggleReplies = { toggleReplies(comment) },
                                    onLoadMoreReplies = { loadMoreReplies(comment) }
                                )
                            }

                            if (isLoadingMore) {
                                item(key = "loading_more") {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = colorPalette.accent,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentItemCard(
    comment: Innertube.Comment,
    repliesState: RepliesState?,
    onToggleReplies: () -> Unit,
    onLoadMoreReplies: () -> Unit,
    isReply: Boolean = false
) {
    val (colorPalette, typography) = LocalAppearance.current
    var isExpanded by remember(comment.id) { mutableStateOf(false) }
    var hasOverflow by remember(comment.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            val avatarSize = if (isReply) 26.dp else 34.dp
            if (comment.authorThumbnailUrl != null) {
                AsyncImage(
                    model = comment.authorThumbnailUrl,
                    contentDescription = comment.authorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(colorPalette.background2)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(colorPalette.background2)
                ) {
                    Image(
                        painter = painterResource(R.drawable.person),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                        modifier = Modifier.size(avatarSize * 0.55f)
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (comment.isPinned) {
                    BasicText(
                        text = "Pinned",
                        style = typography.xxs.semiBold.color(colorPalette.accent)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (comment.isAuthorCreator) {
                        Surface(
                            shape = CircleShape,
                            color = colorPalette.accent
                        ) {
                            BasicText(
                                text = comment.authorName,
                                style = typography.xxs.semiBold.color(colorPalette.onAccent),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        BasicText(
                            text = comment.authorName,
                            style = typography.xxs.semiBold.color(colorPalette.textSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (comment.isAuthorVerified) {
                        Image(
                            painter = painterResource(R.drawable.checkmark),
                            contentDescription = "Verified",
                            colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                            modifier = Modifier.size(11.dp)
                        )
                    }

                    comment.publishedTimeText?.let { time ->
                        BasicText(
                            text = "• $time",
                            style = typography.xxs.medium.color(colorPalette.textDisabled),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                BasicText(
                    text = comment.content,
                    style = typography.xs.color(colorPalette.text),
                    maxLines = if (isExpanded) Int.MAX_VALUE else 5,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { result ->
                        if (!isExpanded) {
                            hasOverflow = result.hasVisualOverflow
                        }
                    }
                )

                if (hasOverflow) {
                    BasicText(
                        text = if (isExpanded) "Show less" else "Read more",
                        style = typography.xxs.semiBold.color(colorPalette.textSecondary),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .animatedClickable { isExpanded = !isExpanded }
                            .padding(vertical = 2.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.thumbs_up),
                            contentDescription = "Likes",
                            colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                            modifier = Modifier.size(13.dp)
                        )
                        BasicText(
                            text = comment.likeCountText ?: "0",
                            style = typography.xxs.medium.color(colorPalette.textSecondary)
                        )
                    }

                    if (!isReply && comment.repliesContinuation != null) {
                        val replyLabel = when {
                            repliesState?.isExpanded == true -> "Hide replies"
                            comment.replyCountText != null -> "${comment.replyCountText} replies"
                            else -> "View replies"
                        }
                        BasicText(
                            text = replyLabel,
                            style = typography.xxs.semiBold.color(colorPalette.accent),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .animatedClickable(onClick = onToggleReplies)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (!isReply && repliesState?.isExpanded == true) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, top = 10.dp)
                    .padding(start = 12.dp)
            ) {
                repliesState.items.forEach { reply ->
                    CommentItemCard(
                        comment = reply,
                        repliesState = null,
                        onToggleReplies = {},
                        onLoadMoreReplies = {},
                        isReply = true
                    )
                }

                if (repliesState.isLoading) {
                    CircularProgressIndicator(
                        color = colorPalette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .size(16.dp)
                    )
                } else if (repliesState.error) {
                    BasicText(
                        text = "Couldn't load replies • Tap to retry",
                        style = typography.xxs.semiBold.color(colorPalette.accent),
                        modifier = Modifier
                            .animatedClickable(onClick = onToggleReplies)
                            .padding(vertical = 4.dp)
                    )
                } else if (repliesState.continuation != null) {
                    BasicText(
                        text = "Load more replies",
                        style = typography.xxs.semiBold.color(colorPalette.accent),
                        modifier = Modifier
                            .animatedClickable(onClick = onLoadMoreReplies)
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
