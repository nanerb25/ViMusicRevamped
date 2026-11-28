package it.vfsfitvnm.innertube.models

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class NextResponse(
    val contents: Contents? = null
) {
    @Serializable
    data class MusicQueueRenderer(
        val content: Content? = null
    ) {
        @Serializable
        data class Content(
            @JsonNames("playlistPanelContinuation")
            val playlistPanelRenderer: PlaylistPanelRenderer? = null
        ) {
            @Serializable
            data class PlaylistPanelRenderer(
                val contents: List<Content>? = null,
                val continuations: List<Continuation>? = null,
            ) {
                @Serializable
                data class Content(
                    val playlistPanelVideoRenderer: PlaylistPanelVideoRenderer? = null,
                    val automixPreviewVideoRenderer: AutomixPreviewVideoRenderer? = null,
                ) {

                    @Serializable
                    data class AutomixPreviewVideoRenderer(
                        val content: Content? = null
                    ) {
                        @Serializable
                        data class Content(
                            val automixPlaylistVideoRenderer: AutomixPlaylistVideoRenderer? = null
                        ) {
                            @Serializable
                            data class AutomixPlaylistVideoRenderer(
                                val navigationEndpoint: NavigationEndpoint? = null
                            )
                        }
                    }
                }
            }
        }
    }

    @Serializable
    data class Contents(
        val singleColumnMusicWatchNextResultsRenderer: SingleColumnMusicWatchNextResultsRenderer? = null
    ) {
        @Serializable
        data class SingleColumnMusicWatchNextResultsRenderer(
            val tabbedRenderer: TabbedRenderer? = null
        ) {
            @Serializable
            data class TabbedRenderer(
                val watchNextTabbedResultsRenderer: WatchNextTabbedResultsRenderer? = null
            ) {
                @Serializable
                data class WatchNextTabbedResultsRenderer(
                    val tabs: List<Tab>? = null
                ) {
                    @Serializable
                    data class Tab(
                        val tabRenderer: TabRenderer? = null
                    ) {
                        @Serializable
                        data class TabRenderer(
                            val content: Content? = null,
                            val endpoint: NavigationEndpoint? = null,
                            val title: String? = null
                        ) {
                            @Serializable
                            data class Content(
                                val musicQueueRenderer: MusicQueueRenderer? = null
                            )
                        }
                    }
                }
            }
        }
    }
}
