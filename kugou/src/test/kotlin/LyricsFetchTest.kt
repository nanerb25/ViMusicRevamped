import it.vfsfitvnm.kugou.BetterLyrics
import it.vfsfitvnm.kugou.KuGou
import it.vfsfitvnm.kugou.LrcLib
import it.vfsfitvnm.kugou.LyricsPlus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get

class LyricsFetchTest {
    @Test
    fun testFetchFallForYouLrcLib() {
        runBlocking {
            val artist = "Secondhand Serenade"
            val title = "Fall For You"
            val duration = 184L

            val lyrics = LrcLib.wordByWordLyrics(artist, title, duration)
            println("=== LRCLib Result for $artist - $title ===")
            println(lyrics?.value)
            assertNotNull(lyrics)
            assertTrue(lyrics!!.value.isNotBlank())
        }
    }

    @Test
    fun testFetchParamoreAllWeKnow() {
        runBlocking {
            val artist = "Paramore"
            val title = "All We Know"
            val duration = 193L

            val lrcLibRes = LrcLib.wordByWordLyrics(artist, title, duration)
            println("=== LRCLib Result for $artist - $title ===")
            println(lrcLibRes?.value)

            val kugouRes = KuGou.wordByWordLyrics(artist, title, duration)?.getOrNull()
            println("=== KuGou Result for $artist - $title ===")
            println("Provider: ${kugouRes?.provider}")
            println(kugouRes?.lyrics?.value)

            val lyricsPlusRes = LyricsPlus.lyrics(artist, title, duration)
            println("=== LyricsPlus Result for $artist - $title ===")
            println(lyricsPlusRes?.value)

            val betterRes = BetterLyrics.lyrics(artist, title, duration)
            println("=== BetterLyrics Result for $artist - $title ===")
            println(betterRes?.value)

            assertTrue(lrcLibRes != null || kugouRes != null || lyricsPlusRes != null || betterRes != null)
        }
    }

    @Test
    fun testFetchGreenDay21Guns() {
        runBlocking {
            val artist = "Green Day"
            val title = "21 Guns"
            val duration = 321L

            val lrcLibRes = LrcLib.wordByWordLyrics(artist, title, duration)
            println("=== LRCLib Result for $artist - $title ===")
            println(lrcLibRes?.value)

            val kugouRes = KuGou.wordByWordLyrics(artist, title, duration)?.getOrNull()
            println("=== KuGou Result for $artist - $title ===")
            println("Provider: ${kugouRes?.provider}")
            println(kugouRes?.lyrics?.value)

            val lyricsPlusRes = LyricsPlus.lyrics(artist, title, duration)
            println("=== LyricsPlus Result for $artist - $title ===")
            println(lyricsPlusRes?.value)

            val betterRes = BetterLyrics.lyrics(artist, title, duration)
            println("=== BetterLyrics Result for $artist - $title ===")
            println(betterRes?.value)

            assertTrue(lrcLibRes != null || kugouRes != null || lyricsPlusRes != null || betterRes != null)
        }
    }

    @Test
    fun testDirectEndpoints() {
        runBlocking {
            val client = HttpClient(OkHttp)
            runCatching {
                val res1 = client.get("https://api.betterlyrics.org/v1/get?artist_name=Paramore&track_name=All%20We%20Know")
                println("BetterLyrics .org status: ${res1.status}")
            }.onFailure { println("BetterLyrics .org error: ${it.message}") }

            runCatching {
                val res2 = client.get("https://lyricsplus.prjktla.my.id/v2/lyrics/get?artist=Paramore&title=All%20We%20Know")
                println("LyricsPlus status: ${res2.status}")
            }.onFailure { println("LyricsPlus error: ${it.message}") }
        }
    }
}
