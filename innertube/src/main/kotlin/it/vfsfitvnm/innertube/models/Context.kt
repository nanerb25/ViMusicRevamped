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
        val visitorData: String? = VisitorData.peek(),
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
        // Prefer direct audio clients. IOS_PRODUCER is a last-resort muxed progressive stream;
        // ExoPlayer can extract its audio when the direct audio profiles are unavailable.
        val DefaultVisionOS = Context(
            client = Client(
                headerClientId = 101,
                clientName = "VISIONOS",
                clientVersion = "0.1",
                platform = "MOBILE",
                deviceMake = "Apple",
                deviceModel = "RealityDevice14,1",
                osName = "visionOS",
                osVersion = "1.3.21O771",
                userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
                referer = "https://www.youtube.com/"
            )
        )

        val DefaultAndroidVR = Context(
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

        val DefaultAndroidVRLegacy = Context(
            client = Client(
                headerClientId = 28,
                clientName = "ANDROID_VR",
                clientVersion = "1.43.32",
                platform = "MOBILE",
                deviceMake = "Oculus",
                deviceModel = "Quest 3",
                osName = "Android",
                osVersion = "12",
                androidSdkVersion = 32,
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.43.32 (Linux; U; Android 12; en_US; Quest 3; Build/SQ3A.220605.009.A1; Cronet/107.0.5284.2)",
                referer = "https://www.youtube.com/"
            )
        )

        val DefaultAndroid = Context(
            client = Client(
                headerClientId = 3,
                clientName = "ANDROID",
                clientVersion = "19.09.35",
                platform = "MOBILE",
                osName = "Android",
                osVersion = "14",
                androidSdkVersion = 34,
                userAgent = "com.google.android.youtube/19.09.35 (Linux; U; Android 14; Build/UP1A.231005.007) gzip",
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

/** Returns a copy of this request context carrying the current installation visitor ID. */
internal suspend fun Context.withVisitorData(): Context =
    copy(client = client.copy(visitorData = VisitorData.get()))

/** Headers required by googlevideo for a stream resolved with this client. */
internal val Context.Client.streamHeaders: Map<String, String>
    get() = buildMap {
        userAgent?.let { put("User-Agent", it) }
        val origin = if (music) "https://music.youtube.com" else "https://www.youtube.com"
        put("Origin", origin)
        put("Referer", referer ?: "$origin/")
    }
