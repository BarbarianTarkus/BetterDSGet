package dev.betterdsget.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserHistoryTest {

    private fun entry(url: String, title: String = url, at: Long = 0L) =
        HistoryEntry(title = title, url = url, visitedAt = at)

    @Test
    fun `new entries are first and revisiting moves the page to the top`() {
        val history = listOf(entry("https://b.test"), entry("https://a.test"))
        val updated = addHistory(history, entry("https://a.test", title = "A again"))

        assertEquals(listOf("https://a.test", "https://b.test"), updated.map { it.url })
        assertEquals("A again", updated.first().title)
    }

    @Test
    fun `history is capped at the limit`() {
        val history = (1..5).map { entry("https://$it.test") }
        val updated = addHistory(history, entry("https://new.test"), limit = 3)

        assertEquals(3, updated.size)
        assertEquals("https://new.test", updated.first().url)
        assertEquals(listOf("https://1.test", "https://2.test"), updated.drop(1).map { it.url })
    }
}
