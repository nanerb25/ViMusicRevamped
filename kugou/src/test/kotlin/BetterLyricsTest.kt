import it.vfsfitvnm.kugou.BetterLyrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BetterLyricsTest {
    @Test
    fun testTtmlParsing() {
        val ttmlSample = """
            <tt xmlns="http://www.w3.org/ns/ttml">
                <body>
                    <div>
                        <p begin="00:12.34" end="00:15.67">
                            <span begin="00:12.34" end="00:13.10">Hello</span>
                            <span begin="00:13.20" end="00:14.00">world</span>
                        </p>
                    </div>
                </body>
            </tt>
        """.trimIndent()

        val parsedLrc = BetterLyrics.parseTtmlToLrc(ttmlSample)
        assertTrue(parsedLrc.contains("[00:12.34]"))
        assertTrue(parsedLrc.contains("<00:12.34>Hello"))
        assertTrue(parsedLrc.contains("<00:13.20>world"))
    }
}
