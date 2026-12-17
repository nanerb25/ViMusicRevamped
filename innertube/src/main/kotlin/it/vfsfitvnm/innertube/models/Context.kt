package it.vfsfitvnm.innertube.models

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import it.vfsfitvnm.innertube.VisitorData
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class Context(
    val client: Client,
    val thirdParty: ThirdParty? = null
) {
    @Serializable
    data class Client(
        val clientName: String,
        val clientVersion: String,
        val clientId: String? = null,
        val osVersion: String? = null,
        val platform: String? = null,
        val userAgent: String? = null,
        val gl: String? = null,
        val hl: String = "en",
        val visitorData: String? = null,
        val androidSdkVersion: Int? = null,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val osName: String? = null,
        val referer: String? = null,
        @Transient val headerClientId: Int? = null,
        @Transient val apiKey: String? = null,
        @Transient val music: Boolean = false
    ) {
        val id: String get() = "$clientName/$clientVersion"
    }

    @Serializable
    data class ThirdParty(
        val embedUrl: String
    )

    companion object {
        // IOS_PRODUCER 0.10 returns full-length, token-free streams that work with open-ended Range requests.
        // VISIONOS and ANDROID profiles are kept as fallbacks because Google caps unauthenticated
        // googlevideo URLs for some profiles at ~60 seconds (403 on subsequent byte ranges).
        val DefaultVisionOS = Context(
            client = Client(
                headerClientId = 101,
                clientName = "VISIONOS",
                clientVersion = "1.02",
                platform = "MOBILE",
                deviceMake = "Apple",
                deviceModel = "RealityDevice14,1",
                osName = "visionOS",
                osVersion = "1.3.21O771",
                userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
                referer = "https://www.youtube.com/"
            )
        )

        val DefaultWebEmbedded = Context(
            client = Client(
                headerClientId = 56,
                clientName = "WEB_EMBEDDED_PLAYER",
                clientVersion = "2.20241001.00.00",
                platform = "DESKTOP",
                userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/15.5 Safari/605.1.15,gzip(gfe)",
                referer = "https://www.youtube.com/"
            ),
            thirdParty = ThirdParty(
                embedUrl = "https://www.youtube.com/"
            )
        )

        val DefaultAndroidVR = Context(
            client = Client(
                headerClientId = 28,
                clientName = "ANDROID_VR",
                clientVersion = "1.71.26",
                platform = "MOBILE",
                deviceMake = "Oculus",
                deviceModel = "Quest 3",
                osName = "Android",
                osVersion = "14",
                androidSdkVersion = 34,
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.71.26 (Linux; U; Android 14; eureka-user Build/UQ1A.240105.004) gzip",
                referer = "https://www.youtube.com/"
            )
        )

        val DefaultAndroidVRLegacy = Context(
            client = Client(
                headerClientId = 28,
                clientName = "ANDROID_VR",
                clientVersion = "1.65.10",
                platform = "MOBILE",
                deviceMake = "Oculus",
                deviceModel = "Quest 3",
                osName = "Android",
                osVersion = "12L",
                androidSdkVersion = 32,
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
                referer = "https://www.youtube.com/"
            )
        )

        val DefaultAndroid = Context(
            client = Client(
                headerClientId = 3,
                clientName = "ANDROID",
                clientVersion = "20.10.38",
                platform = "MOBILE",
                deviceMake = "Google",
                deviceModel = "Pixel 8",
                osName = "Android",
                osVersion = "15",
                androidSdkVersion = 35,
                userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 15; en_US; Pixel 8 Build/AP4A.250205.002) gzip",
                referer = "https://www.youtube.com/"
            )
        )

        val DefaultWeb = YouTubeClient.WEB_REMIX.toContext()

        val DefaultIOSProducer = Context(
            client = Client(
                headerClientId = 92,
                clientName = "IOS_PRODUCER",
                clientVersion = "0.10",
                deviceMake = "Apple",
                deviceModel = "iPhone16,2",
                osName = "iPhone",
                osVersion = "18.6.2.22G100",
                userAgent = "com.google.ios.youtubeproducer/0.10 (iPhone16,2; U; CPU iOS 18_6_2 like Mac OS X;)",
                referer = "https://www.youtube.com/"
            )
        )

        val DefaultYouTubeWeb = Context(
            client = Client(
                headerClientId = 1,
                clientName = "WEB",
                clientVersion = "2.20250401.01.00",
                platform = "DESKTOP",
                userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36",
                referer = "https://www.youtube.com/",
                music = false
            )
        )
    }
}

/**
 * Applies the HTTP headers associated with an Innertube client context. The body context alone
 * is not enough for some current YouTube Music endpoints; the request headers must identify
 * the same client as well.
 */
internal fun HttpRequestBuilder.applyContext(context: Context) {
    val client = context.client

    header("X-Youtube-Bootstrap-Logged-In", "false")
    (client.headerClientId?.toString() ?: client.clientId)?.let {
        header("X-YouTube-Client-Name", it)
    }
    header("X-YouTube-Client-Version", client.clientVersion)
    client.userAgent?.let { header("User-Agent", it) }
    client.visitorData?.let { header("X-Goog-Visitor-Id", it) }
    val origin = if (client.music) "https://music.youtube.com" else "https://www.youtube.com"
    header("Origin", origin)
    header("x-origin", origin)
    header("Referer", client.referer ?: "$origin/")

    client.apiKey?.let { apiKey ->
        header("X-Goog-Api-Key", apiKey)
        parameter("key", apiKey)
    }
}

/**
 * Attaches the appropriate visitor ID for the target domain:
 * - YouTube Music web endpoints (`music = true`) receive the `music.youtube.com` visitor ID.
 * - Mobile/player YouTube clients (`music = false`) receive a `www.youtube.com` visitor ID minted
 *   via `/youtubei/v1/visitor_id`.
 */
internal suspend fun Context.withVisitorData(): Context =
    if (client.music) {
        copy(client = client.copy(visitorData = VisitorData.get()))
    } else {
        copy(client = client.copy(visitorData = VisitorData.getYouTubeVisitorData()))
    }

/** Headers required by googlevideo for a stream resolved with this client. */
internal val Context.Client.streamHeaders: Map<String, String>
    get() = buildMap {
        userAgent?.let { put("User-Agent", it) }
        val origin = if (music) "https://music.youtube.com" else "https://www.youtube.com"
        put("Origin", origin)
        put("Referer", referer ?: "$origin/")
    }
