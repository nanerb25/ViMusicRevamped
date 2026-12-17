package it.vfsfitvnm.innertube.models

import kotlinx.serialization.Serializable

@Serializable
data class ButtonRenderer(
    val navigationEndpoint: NavigationEndpoint? = null,
    val subscribeButtonRenderer: SubscribeButtonRenderer? = null
) {
    @Serializable
    data class SubscribeButtonRenderer(
        val subscriberCountText: Runs? = null
    )
}
