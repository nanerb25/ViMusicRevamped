import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.PlayerBody
import it.vfsfitvnm.innertube.requests.commentsPage
import it.vfsfitvnm.innertube.requests.commentsSummary
import it.vfsfitvnm.innertube.requests.nextPage
import it.vfsfitvnm.innertube.requests.player
import it.vfsfitvnm.innertube.requests.queue
import it.vfsfitvnm.innertube.requests.searchPage
import it.vfsfitvnm.innertube.utils.from
import it.vfsfitvnm.innertube.requests.searchPage
import it.vfsfitvnm.innertube.utils.from
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Test {
    @Test
    fun testRadioAndQueueFetch() {
        runBlocking {
            val videoId = "mGUjVbsYG6E"
            val queueRes = Innertube.queue(videoIds = listOf(videoId))
            val items = queueRes?.getOrNull()

            val nextRes = Innertube.nextPage(videoId = videoId, playlistId = "RDAMVM$videoId")
            val nextItems = nextRes?.getOrNull()?.itemsPage?.items

            val text = "VideoId: $videoId\n" +
                    "Queue count: ${items?.size ?: 0}\n" +
                    "NextPage count: ${nextItems?.size ?: 0}\n" +
                    "First Queue song: ${items?.firstOrNull()?.info?.name}\n" +
                    "First NextPage song: ${nextItems?.firstOrNull()?.info?.name}\n"
            File("test_output.txt").writeText(text)
        }
    }

    @Test
    fun testCommentsAndVideoPlaybackFetch() {
        runBlocking {
            val videoId = "dQw4w9WgXcQ"
            val summary = Innertube.commentsSummary(videoId)?.getOrThrow()
            assertTrue("Expected comments to be enabled for $videoId", summary?.isEnabled == true)
            val cont = summary?.continuation
            assertTrue("Expected continuation token", !cont.isNullOrBlank())

            val page = Innertube.commentsPage(cont!!)?.getOrThrow()
            assertTrue("Expected comments list not empty", !page?.comments.isNullOrEmpty())

            val disabledVideoId = "XqZsoesa55w" // Baby Shark (Made for Kids - comments disabled)
            val disabledSummary = Innertube.commentsSummary(disabledVideoId)?.getOrThrow()
            assertTrue("Expected comments disabled for $disabledVideoId", disabledSummary?.isEnabled == false)

            val playerRes = Innertube.player(PlayerBody(videoId = videoId), preferVideo = true)?.getOrThrow()
            val adaptiveVideo = playerRes?.streamingData?.bestAdaptiveVideoFormat
            val muxedVideo = playerRes?.streamingData?.highestQualityMuxedVideoFormat
            assertTrue("Expected video format", adaptiveVideo != null || muxedVideo != null)
        }
    }

    @Test
    fun testDefaultPlayerContext() {
        runBlocking {
            val videoId = "DenY8hEIpsk"
            val res = Innertube.player(PlayerBody(videoId = videoId))?.getOrThrow()
            val audioFmt = res?.streamingData?.highestQualityFormat
            val url = audioFmt?.url
            assertTrue("Expected audio URL for default player request", url != null)

            val headers = res!!.streamHeaders
            val client = java.net.http.HttpClient.newHttpClient()

            val req1 = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url!!))
                .header("Range", "bytes=0-1024")
            headers.forEach { (k, v) -> req1.header(k, v) }
            val resp1 = client.send(req1.build(), java.net.http.HttpResponse.BodyHandlers.discarding())

            val req2 = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url))
                .header("Range", "bytes=2000000-2001024")
            headers.forEach { (k, v) -> req2.header(k, v) }
            val resp2 = client.send(req2.build(), java.net.http.HttpResponse.BodyHandlers.discarding())

            org.junit.Assert.assertEquals("Expected client key IOS_PRODUCER/0.10", "IOS_PRODUCER/0.10", res.clientKey)
            org.junit.Assert.assertEquals("Expected Range1 206", 206, resp1.statusCode())
            org.junit.Assert.assertEquals("Expected Range2 206", 206, resp2.statusCode())
        }
    }
}
