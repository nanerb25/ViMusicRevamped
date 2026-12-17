package it.vfsfitvnm.innertube.requests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.VisitorData
import it.vfsfitvnm.innertube.models.Context
import it.vfsfitvnm.innertube.models.applyContext
import it.vfsfitvnm.innertube.models.bodies.ContinuationBody
import it.vfsfitvnm.innertube.models.bodies.NextBody
import it.vfsfitvnm.innertube.models.withVisitorData
import it.vfsfitvnm.innertube.utils.runCatchingNonCancellable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
private data class YouTubeNextBody(
    val context: Context,
    val videoId: String
)

private fun JsonElement?.asObjectOrNull(): JsonObject? = this as? JsonObject
private fun JsonElement?.asArrayOrNull(): JsonArray? = this as? JsonArray
private fun JsonElement?.asStringOrNull(): String? = (this as? JsonPrimitive)?.contentOrNull
private fun JsonElement?.asBooleanOrNull(): Boolean? = (this as? JsonPrimitive)?.booleanOrNull

private fun JsonElement?.extractText(): String? {
    val obj = asObjectOrNull() ?: return asStringOrNull()
    obj["simpleText"].asStringOrNull()?.let { return it }
    obj["content"].asStringOrNull()?.let { return it }
    val runs = obj["runs"].asArrayOrNull() ?: return null
    val joined = buildString {
        runs.forEach { run ->
            run.asObjectOrNull()?.get("text").asStringOrNull()?.let(::append)
        }
    }
    return joined.takeIf { it.isNotEmpty() }
}

private fun JsonObject.extractThumbnailUrl(): String? {
    val sources = this["sources"].asArrayOrNull()
        ?: this["thumbnails"].asArrayOrNull()
        ?: return null
    return sources
        .mapNotNull { it.asObjectOrNull()?.get("url").asStringOrNull() }
        .lastOrNull()
}

private fun JsonObject.findContinuationToken(): String? {
    this["continuationItemRenderer"]
        .asObjectOrNull()
        ?.get("continuationEndpoint")
        .asObjectOrNull()
        ?.get("continuationCommand")
        .asObjectOrNull()
        ?.get("token")
        .asStringOrNull()
        ?.let { return it }

    this["continuationEndpoint"]
        .asObjectOrNull()
        ?.get("continuationCommand")
        .asObjectOrNull()
        ?.get("token")
        .asStringOrNull()
        ?.let { return it }

    this["button"]
        .asObjectOrNull()
        ?.get("buttonRenderer")
        .asObjectOrNull()
        ?.get("command")
        .asObjectOrNull()
        ?.get("continuationCommand")
        .asObjectOrNull()
        ?.get("token")
        .asStringOrNull()
        ?.let { return it }

    return null
}

suspend fun Innertube.commentsSummary(videoId: String): Result<Innertube.CommentsSummary>? =
    runCatchingNonCancellable {
        suspend fun fetchWatchNext(forceRefreshVisitor: Boolean): JsonObject {
            val baseContext = if (forceRefreshVisitor) {
                val freshVisitor = VisitorData.refreshYouTubeVisitorData()
                Context.DefaultYouTubeWeb.copy(
                    client = Context.DefaultYouTubeWeb.client.copy(visitorData = freshVisitor)
                )
            } else {
                Context.DefaultYouTubeWeb.withVisitorData()
            }
            val body = YouTubeNextBody(context = baseContext, videoId = videoId)
            val response = client.post(YOUTUBE_NEXT) {
                setBody(body)
                applyContext(baseContext)
            }.body<JsonObject>()
            VisitorData.updateYouTubeVisitorData(
                response["responseContext"]
                    .asObjectOrNull()
                    ?.get("visitorData")
                    .asStringOrNull()
            )
            return response
        }

        var response = fetchWatchNext(forceRefreshVisitor = false)
        if (response["engagementPanels"] == null) {
            response = fetchWatchNext(forceRefreshVisitor = true)
        }

        val panels = response["engagementPanels"].asArrayOrNull().orEmpty()
        val commentsPanel = panels.firstNotNullOfOrNull { element ->
            val renderer = element.asObjectOrNull()
                ?.get("engagementPanelSectionListRenderer")
                .asObjectOrNull()
                ?: return@firstNotNullOfOrNull null
            val identifier = renderer["panelIdentifier"].asStringOrNull()
                ?: renderer["targetId"].asStringOrNull()
            if (identifier == "engagement-panel-comments-section" ||
                identifier == "shorts-engagement-panel-comments-section"
            ) {
                renderer
            } else {
                null
            }
        }

        if (commentsPanel == null) {
            return@runCatchingNonCancellable Innertube.CommentsSummary(
                isEnabled = false,
                commentCountText = null,
                continuation = null,
                sortOptions = emptyList()
            )
        }

        val headerRenderer = commentsPanel["header"]
            .asObjectOrNull()
            ?.get("engagementPanelTitleHeaderRenderer")
            .asObjectOrNull()

        val commentCountText = headerRenderer
            ?.get("contextualInfo")
            .extractText()
            ?.takeIf { it.isNotBlank() }

        val sortOptions = headerRenderer
            ?.get("menu")
            .asObjectOrNull()
            ?.get("sortFilterSubMenuRenderer")
            .asObjectOrNull()
            ?.get("subMenuItems")
            .asArrayOrNull()
            .orEmpty()
            .mapNotNull { item ->
                val obj = item.asObjectOrNull() ?: return@mapNotNull null
                val title = obj["title"].asStringOrNull() ?: return@mapNotNull null
                val token = obj["serviceEndpoint"]
                    .asObjectOrNull()
                    ?.get("continuationCommand")
                    .asObjectOrNull()
                    ?.get("token")
                    .asStringOrNull()
                    ?: return@mapNotNull null
                Innertube.CommentSortOption(
                    title = title,
                    continuation = token,
                    selected = obj["selected"].asBooleanOrNull() == true
                )
            }

        val sectionContents = commentsPanel["content"]
            .asObjectOrNull()
            ?.get("sectionListRenderer")
            .asObjectOrNull()
            ?.get("contents")
            .asArrayOrNull()
            .orEmpty()

        var initialContinuation: String? = null
        var hasDisabledMessage = false

        sectionContents.forEach { sectionElement ->
            val sectionObj = sectionElement.asObjectOrNull() ?: return@forEach
            sectionObj.findContinuationToken()?.let { if (initialContinuation == null) initialContinuation = it }
            if (sectionObj["messageRenderer"] != null) {
                hasDisabledMessage = true
            }

            val itemSectionContents = sectionObj["itemSectionRenderer"]
                .asObjectOrNull()
                ?.get("contents")
                .asArrayOrNull()
                .orEmpty()

            itemSectionContents.forEach { itemElement ->
                val itemObj = itemElement.asObjectOrNull() ?: return@forEach
                itemObj.findContinuationToken()?.let { if (initialContinuation == null) initialContinuation = it }
                if (itemObj["messageRenderer"] != null) {
                    hasDisabledMessage = true
                }
            }
        }

        val resolvedContinuation = initialContinuation
            ?: sortOptions.firstOrNull { it.selected }?.continuation
            ?: sortOptions.firstOrNull()?.continuation

        val isEnabled = !hasDisabledMessage && resolvedContinuation != null

        Innertube.CommentsSummary(
            isEnabled = isEnabled,
            commentCountText = if (isEnabled) commentCountText else null,
            continuation = if (isEnabled) resolvedContinuation else null,
            sortOptions = if (isEnabled) sortOptions else emptyList()
        )
    }

suspend fun Innertube.commentsPage(continuation: String): Result<Innertube.CommentsPage>? =
    runCatchingNonCancellable {
        val requestContext = Context.DefaultYouTubeWeb.withVisitorData()
        val body = ContinuationBody(context = requestContext, continuation = continuation)
        val response = client.post(YOUTUBE_NEXT) {
            setBody(body)
            applyContext(requestContext)
        }.body<JsonObject>()

        val entityPayloadsByKey = mutableMapOf<String, JsonObject>()
        val toolbarStatesByKey = mutableMapOf<String, JsonObject>()

        val mutations = response["frameworkUpdates"]
            .asObjectOrNull()
            ?.get("entityBatchUpdate")
            .asObjectOrNull()
            ?.get("mutations")
            .asArrayOrNull()
            .orEmpty()

        mutations.forEach { mutationElement ->
            val mutation = mutationElement.asObjectOrNull() ?: return@forEach
            val entityKey = mutation["entityKey"].asStringOrNull()
            val payload = mutation["payload"].asObjectOrNull() ?: return@forEach

            payload["commentEntityPayload"].asObjectOrNull()?.let { commentPayload ->
                val key = entityKey ?: commentPayload["key"].asStringOrNull()
                if (key != null) entityPayloadsByKey[key] = commentPayload
            }
            payload["engagementToolbarStateEntityPayload"].asObjectOrNull()?.let { toolbarState ->
                val key = entityKey ?: toolbarState["key"].asStringOrNull()
                if (key != null) toolbarStatesByKey[key] = toolbarState
            }
        }

        val comments = mutableListOf<Innertube.Comment>()
        var nextContinuation: String? = null

        fun parseCommentViewModel(
            viewModel: JsonObject,
            repliesContinuation: String?
        ): Innertube.Comment? {
            val commentKey = viewModel["commentKey"].asStringOrNull() ?: return null
            val payload = entityPayloadsByKey[commentKey] ?: return null
            val properties = payload["properties"].asObjectOrNull() ?: return null
            val author = payload["author"].asObjectOrNull()
            val toolbar = payload["toolbar"].asObjectOrNull()
            val avatar = payload["avatar"].asObjectOrNull()

            val commentId = properties["commentId"].asStringOrNull()
                ?: viewModel["commentId"].asStringOrNull()
                ?: commentKey
            val content = properties["content"].extractText() ?: return null
            val publishedTime = properties["publishedTime"].extractText()
                ?: properties["publishedTimeText"].extractText()
            val authorName = author?.get("displayName").asStringOrNull()
                ?: author?.get("name").extractText()
                ?: "Unknown"
            val authorChannelId = author?.get("channelId").asStringOrNull()
            val authorThumbnailUrl = avatar?.get("image").asObjectOrNull()?.extractThumbnailUrl()
                ?: author?.get("avatarThumbnailUrl").asStringOrNull()
            val isVerified = author?.get("isVerified").asBooleanOrNull() == true
            val isCreator = author?.get("isArtist").asBooleanOrNull() == true ||
                author?.get("isCreator").asBooleanOrNull() == true
            val isPinned = viewModel["pinnedText"] != null ||
                properties["replyLevel"].asStringOrNull() == "PINNED"

            val toolbarStateKey = viewModel["toolbarStateKey"].asStringOrNull()
            val toolbarState = toolbarStateKey?.let { toolbarStatesByKey[it] }
            val likeCount = toolbar?.get("likeCountNotliked").asStringOrNull()
                ?: toolbar?.get("likeCountLiked").asStringOrNull()
                ?: toolbarState?.get("likeCountNotliked").asStringOrNull()
            val replyCount = toolbar?.get("replyCount").asStringOrNull()
                ?.takeIf { it.isNotBlank() && it != "0" }

            return Innertube.Comment(
                id = commentId,
                authorName = authorName,
                authorThumbnailUrl = authorThumbnailUrl,
                authorChannelId = authorChannelId,
                isAuthorVerified = isVerified,
                isAuthorCreator = isCreator,
                isPinned = isPinned,
                publishedTimeText = publishedTime,
                content = content,
                likeCountText = likeCount?.takeIf { it.isNotBlank() && it != "0" },
                replyCountText = replyCount,
                repliesContinuation = repliesContinuation
            )
        }

        fun parseLegacyCommentRenderer(
            renderer: JsonObject,
            repliesContinuation: String?
        ): Innertube.Comment? {
            val commentId = renderer["commentId"].asStringOrNull() ?: return null
            val content = renderer["contentText"].extractText() ?: return null
            val authorName = renderer["authorText"].extractText() ?: "Unknown"
            val authorThumbnailUrl = renderer["authorThumbnail"].asObjectOrNull()?.extractThumbnailUrl()
            val authorChannelId = renderer["authorEndpoint"]
                .asObjectOrNull()
                ?.get("browseEndpoint")
                .asObjectOrNull()
                ?.get("browseId")
                .asStringOrNull()
            val publishedTime = renderer["publishedTimeText"].extractText()
            val likeCount = renderer["voteCount"].extractText()
                ?: renderer["likeCount"].asStringOrNull()
            val replyCount = renderer["replyCount"].asStringOrNull()
            val isCreator = renderer["authorIsChannelOwner"].asBooleanOrNull() == true
            val isPinned = renderer["pinnedCommentBadge"] != null
            val isVerified = renderer["authorCommentBadge"]
                .asObjectOrNull()
                ?.get("authorCommentBadgeRenderer")
                .asObjectOrNull()
                ?.get("icon")
                .asObjectOrNull()
                ?.get("iconType")
                .asStringOrNull()
                ?.contains("CHECK", ignoreCase = true) == true

            return Innertube.Comment(
                id = commentId,
                authorName = authorName,
                authorThumbnailUrl = authorThumbnailUrl,
                authorChannelId = authorChannelId,
                isAuthorVerified = isVerified,
                isAuthorCreator = isCreator,
                isPinned = isPinned,
                publishedTimeText = publishedTime,
                content = content,
                likeCountText = likeCount?.takeIf { it.isNotBlank() && it != "0" },
                replyCountText = replyCount?.takeIf { it.isNotBlank() && it != "0" },
                repliesContinuation = repliesContinuation
            )
        }

        fun extractRepliesContinuation(thread: JsonObject): String? {
            val replyContents = thread["replies"]
                .asObjectOrNull()
                ?.get("commentRepliesRenderer")
                .asObjectOrNull()
                ?.get("contents")
                .asArrayOrNull()
                .orEmpty()
            return replyContents.firstNotNullOfOrNull { it.asObjectOrNull()?.findContinuationToken() }
        }

        fun processContinuationItems(items: JsonArray) {
            items.forEach { element ->
                val obj = element.asObjectOrNull() ?: return@forEach

                obj.findContinuationToken()?.let { token ->
                    nextContinuation = token
                    return@forEach
                }

                obj["commentThreadRenderer"].asObjectOrNull()?.let { thread ->
                    val repliesCont = extractRepliesContinuation(thread)
                    val vm = thread["commentViewModel"]
                        .asObjectOrNull()
                        ?.let { outer -> outer["commentViewModel"].asObjectOrNull() ?: outer }
                    if (vm != null) {
                        parseCommentViewModel(vm, repliesCont)?.let(comments::add)
                    } else {
                        thread["comment"]
                            .asObjectOrNull()
                            ?.get("commentRenderer")
                            .asObjectOrNull()
                            ?.let { parseLegacyCommentRenderer(it, repliesCont) }
                            ?.let(comments::add)
                    }
                    return@forEach
                }

                // Reply item (no commentThreadRenderer wrapper)
                obj["commentViewModel"].asObjectOrNull()?.let { vm ->
                    val inner = vm["commentViewModel"].asObjectOrNull() ?: vm
                    parseCommentViewModel(inner, null)?.let(comments::add)
                    return@forEach
                }

                obj["commentRenderer"].asObjectOrNull()?.let { renderer ->
                    parseLegacyCommentRenderer(renderer, null)?.let(comments::add)
                }
            }
        }

        val endpoints = response["onResponseReceivedEndpoints"].asArrayOrNull()
            ?: response["onResponseReceivedActions"].asArrayOrNull()
            ?: JsonArray(emptyList())

        endpoints.forEach { endpointElement ->
            val endpoint = endpointElement.asObjectOrNull() ?: return@forEach
            endpoint["reloadContinuationItemsCommand"]
                .asObjectOrNull()
                ?.get("continuationItems")
                .asArrayOrNull()
                ?.let(::processContinuationItems)

            endpoint["appendContinuationItemsAction"]
                .asObjectOrNull()
                ?.get("continuationItems")
                .asArrayOrNull()
                ?.let(::processContinuationItems)
        }

        Innertube.CommentsPage(
            comments = comments,
            continuation = nextContinuation
        )
    }
