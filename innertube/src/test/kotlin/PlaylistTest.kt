import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.requests.playlistPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistTest {
    @Test
    fun testVLRDCLAKPlaylistFallback() = runBlocking {
        val rdId = "VLRDCLAK5uy_mzE-hKfgQBgAY_ZN4O85nOo_H9UOP47Mc"
        val pageRes = Innertube.playlistPage(rdId)
        println("=== VLRDCLAK PLAYLIST PAGE RESULT ===")
        println("Result: $pageRes")
        assertNotNull(pageRes)
        val page = pageRes?.getOrNull()
        assertNotNull(page)
        println("Title: ${page?.title}, Songs count: ${page?.songsPage?.items?.size}")
        if (page?.songsPage?.items?.isNotEmpty() == true) {
            println("First song title: ${page.songsPage.items.first().info?.name}")
        }
        assertTrue(page?.songsPage?.items?.isNotEmpty() == true)
    }
}
