package dev.betterdsget.ui.components

import dev.betterdsget.data.TitleTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagsTest {

    private val title =
        "[Erai-raws] Tank Chair - 11 [1080p AMZN WEBRip HEVC EAC3] [MultiSub][6F1A4676]"

    @Test
    fun `default matching is a case insensitive substring`() {
        val tags = listOf(TitleTag("1080"), TitleTag("HEVC"), TitleTag("multisub"))

        assertEquals(listOf("1080", "HEVC", "multisub"), tags.matching(title).map { it.text })
    }

    @Test
    fun `case sensitive tags need the exact capitalisation`() {
        val lower = TitleTag("multisub", caseSensitive = true)
        val exact = TitleTag("MultiSub", caseSensitive = true)
        val insensitive = TitleTag("multisub")

        assertFalse(lower.matches(title))
        assertTrue(exact.matches(title))
        assertTrue(insensitive.matches(title))
        assertTrue(TitleTag("HEVC", caseSensitive = true).matches(title))
        assertFalse(TitleTag("hevc", caseSensitive = true).matches(title))
    }

    @Test
    fun `quick filter requires every selected tag`() {
        val selected = listOf(TitleTag("1080"), TitleTag("hevc"))

        assertTrue(selected.allMatch(title))
        assertFalse((selected + TitleTag("x265")).allMatch(title))
        assertTrue(emptyList<TitleTag>().allMatch(title))
    }

    @Test
    fun `blank tags never match`() {
        assertFalse(TitleTag("   ").matches(title))
        assertTrue(listOf(TitleTag(" ")).matching(title).isEmpty())
    }
}
