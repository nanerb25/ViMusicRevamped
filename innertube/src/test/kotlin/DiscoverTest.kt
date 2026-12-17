import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.bodies.BrowseBody
import it.vfsfitvnm.innertube.requests.browse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverTest {
    @Test
    fun testMoodsAndGenresFullBrowse() = runBlocking {
        val result = Innertube.browse(BrowseBody(browseId = "FEmusic_moods_and_genres"))
        println("=== BROWSE MOODS & GENRES RESULT ===")
        println("Title: ${result?.getOrNull()?.title}")
        println("Sections count: ${result?.getOrNull()?.items?.size}")
        result?.getOrNull()?.items?.forEachIndexed { index, section ->
            println("Section $index: '${section.title}' -> ${section.items.size} items")
            if (section.items.isNotEmpty()) {
                val first = section.items.first()
                println("   First item: $first")
            }
        }
        assertNotNull(result)
        assertTrue(result!!.getOrNull()?.items?.isNotEmpty() == true)
    }
}
