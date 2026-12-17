package com.nanerbs25.vimusicrevamped.ui.screens.searchresult

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.vfsfitvnm.compose.persist.persist
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.utils.plus
import com.nanerbs25.vimusicrevamped.LocalPlayerAwareWindowInsets
import com.nanerbs25.vimusicrevamped.ui.components.ShimmerHost
import com.nanerbs25.vimusicrevamped.ui.components.themed.FloatingActionsContainerWithScrollToTop
import com.nanerbs25.vimusicrevamped.ui.components.themed.HeaderScrollProvider
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.secondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

@ExperimentalAnimationApi
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T : Innertube.Item> ItemsPage(
    tag: String,
    headerContent: @Composable (textButton: (@Composable () -> Unit)?) -> Unit = {},
    itemContent: @Composable LazyItemScope.(T) -> Unit,
    itemPlaceholderContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    initialPlaceholderCount: Int = 8,
    continuationPlaceholderCount: Int = 3,
    emptyItemsText: String = "No items found",
    itemsPageProvider: (suspend (String?) -> Result<Innertube.ItemsPage<T>?>?)? = null,
) = ItemsPage(
    tag = tag,
    headerContent = headerContent,
    itemContentWithList = { item, _, _ -> itemContent(item) },
    itemPlaceholderContent = itemPlaceholderContent,
    modifier = modifier,
    initialPlaceholderCount = initialPlaceholderCount,
    continuationPlaceholderCount = continuationPlaceholderCount,
    emptyItemsText = emptyItemsText,
    itemsPageProvider = itemsPageProvider
)

@ExperimentalAnimationApi
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T : Innertube.Item> ItemsPage(
    tag: String,
    headerContent: @Composable (textButton: (@Composable () -> Unit)?) -> Unit = {},
    itemContentWithList: @Composable LazyItemScope.(item: T, index: Int, items: List<T>) -> Unit,
    itemPlaceholderContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    initialPlaceholderCount: Int = 8,
    continuationPlaceholderCount: Int = 3,
    emptyItemsText: String = "No items found",
    itemsPageProvider: (suspend (String?) -> Result<Innertube.ItemsPage<T>?>?)? = null,
) {
    val (_, typography) = LocalAppearance.current
    val updatedItemsPageProvider by rememberUpdatedState(itemsPageProvider)
    val lazyListState = rememberLazyListState()

    var itemsPage by persist<Innertube.ItemsPage<T>?>(tag)
    var inFlightKey by remember(tag) { mutableStateOf<String?>(null) }
    var lastRequestedKey by remember(tag) { mutableStateOf<String?>(null) }
    var loadFailed by remember(tag) { mutableStateOf(false) }
    var retryGeneration by remember(tag) { mutableIntStateOf(0) }
    val providerReady = updatedItemsPageProvider != null

    // Some detail screens receive their paging provider only after the parent page loads.
    // Restart when that provider becomes available instead of leaving the skeleton forever.
    LaunchedEffect(lazyListState, tag, retryGeneration, providerReady) {
        if (!providerReady) return@LaunchedEffect

        // Include page size and continuation in the signal. Watching only whether the loading
        // row is visible fails when the next page is appended but that row stays visible.
        snapshotFlow {
            val layout = lazyListState.layoutInfo
            val lastVisibleIndex = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            val totalItems = layout.totalItemsCount
            val nearEnd = totalItems == 0 || lastVisibleIndex >= (totalItems - 4).coerceAtLeast(0)
            val pageSize = itemsPage?.items?.size ?: 0
            val continuation = itemsPage?.continuation
            val isComplete = itemsPage != null && continuation == null
            val requestKey = "$pageSize:${continuation.orEmpty()}"
            val isLoading = inFlightKey != null
            PagingSignal(nearEnd, isComplete, isLoading, requestKey, continuation)
        }
            .distinctUntilChanged()
            .collect { signal ->
                if (!signal.nearEnd || signal.isComplete || signal.isLoading) return@collect
                if (lastRequestedKey == signal.requestKey) return@collect

                // A null page means the first request. A non-null token requests a continuation.
                lastRequestedKey = signal.requestKey
                inFlightKey = signal.requestKey
                loadFailed = false

                try {
                    val currentProvider = updatedItemsPageProvider
                    val result = withContext(Dispatchers.IO) {
                        currentProvider?.invoke(signal.continuation)
                    }

                    if (result == null) {
                        // A missing provider result is not a completed page. Surface a retry
                        // action rather than leaving the sentinel spinning forever.
                        loadFailed = true
                    } else {
                        result.fold(
                            onSuccess = { nextPage ->
                                if (nextPage == null) {
                                    if (itemsPage == null) {
                                        itemsPage = Innertube.ItemsPage<T>(null, null)
                                    } else {
                                        // A successful empty continuation means the source is done.
                                        itemsPage = Innertube.ItemsPage(itemsPage?.items, null)
                                    }
                                } else {
                                    val currentPage = itemsPage
                                    itemsPage = if (currentPage == null || signal.continuation == null) {
                                        nextPage
                                    } else if (currentPage.continuation == signal.continuation) {
                                        currentPage + nextPage
                                    } else {
                                        currentPage
                                    }
                                }
                            },
                            onFailure = {
                                loadFailed = true
                            }
                        )
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    loadFailed = true
                } finally {
                    inFlightKey = null
                }
            }
    }

    Box {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current
                .only(WindowInsetsSides.Bottom + WindowInsetsSides.End).asPaddingValues(),
            modifier = modifier.fillMaxSize()
        ) {
            stickyHeader(
                key = "header",
                contentType = "header",
            ) {
                HeaderScrollProvider(lazyListState = lazyListState) {
                    headerContent(null)
                }
            }

            val currentItemList = itemsPage?.items ?: emptyList()
            itemsIndexed(
                items = currentItemList,
                key = { index, item -> "${item.key}_$index" }
            ) { index, item ->
                itemContentWithList(item, index, currentItemList)
            }

            if (itemsPage != null && itemsPage?.items.isNullOrEmpty() && !loadFailed) {
                item(key = "empty") {
                    Text(
                        text = emptyItemsText,
                        style = typography.xs.secondary.center,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 32.dp)
                            .fillMaxWidth()
                    )
                }
            }

            if (loadFailed) {
                item(key = "page-error") {
                    val palette = LocalAppearance.current.colorPalette
                    androidx.compose.foundation.layout.Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = "Couldn't load more results",
                            color = palette.textSecondary,
                            style = typography.xs.secondary,
                        )
                        TextButton(
                            onClick = {
                                loadFailed = false
                                lastRequestedKey = null
                                retryGeneration++
                            }
                        ) {
                            Text(
                                text = "Try again",
                                color = palette.accent,
                                fontWeight = FontWeight.Normal,
                            )
                        }
                    }
                }
            } else if (itemsPage == null || itemsPage?.continuation != null) {
                item(key = "loading") {
                    val isFirstLoad = itemsPage?.items.isNullOrEmpty()
                    ShimmerHost(
                        modifier = Modifier
                            .run { if (isFirstLoad) fillParentMaxSize() else this }
                    ) {
                        repeat(
                            if (isFirstLoad) initialPlaceholderCount else continuationPlaceholderCount
                        ) {
                            itemPlaceholderContent()
                        }
                    }
                }
            }
        }

        FloatingActionsContainerWithScrollToTop(lazyListState = lazyListState)
    }
}

private data class PagingSignal(
    val nearEnd: Boolean,
    val isComplete: Boolean,
    val isLoading: Boolean,
    val requestKey: String,
    val continuation: String?,
)
