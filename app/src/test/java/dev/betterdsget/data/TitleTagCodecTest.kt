package dev.betterdsget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TitleTagCodecTest {

    @Test
    fun `round trip keeps the case flag and the chosen colour`() {
        val tags = listOf(
            TitleTag("1080"),
            TitleTag("HEVC", caseSensitive = true, colorIndex = 4),
        )

        val decoded = TitleTagCodec.decode(TitleTagCodec.encode(tags))

        assertEquals(tags, decoded)
    }

    @Test
    fun `garbage and blank entries decode to a clean list`() {
        assertTrue(TitleTagCodec.decode("not json").isEmpty())
        assertTrue(TitleTagCodec.decode(null).isEmpty())

        val decoded = TitleTagCodec.decode("""[{"text":"  "},{"text":"1080"}]""")

        assertEquals(listOf("1080"), decoded.map { it.text })
    }
}
