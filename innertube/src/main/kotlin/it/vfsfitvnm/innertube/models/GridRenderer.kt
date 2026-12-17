package it.vfsfitvnm.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class GridRenderer(
    val items: List<Item>? = null,
    val header: Header? = null
) {
    @Serializable
    data class Item(
        val musicTwoRowItemRenderer: MusicTwoRowItemRenderer? = null,
        val musicNavigationButtonRenderer: MusicNavigationButtonRenderer? = null
    )

    @Serializable
    data class Header(
        val gridHeaderRenderer: GridHeaderRenderer? = null
    )

    @Serializable
    data class GridHeaderRenderer(
        val title: Runs? = null
    )
}
