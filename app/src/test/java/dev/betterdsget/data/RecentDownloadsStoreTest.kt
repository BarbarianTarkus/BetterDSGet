package dev.betterdsget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentDownloadsStoreTest {

    private fun item(
        id: String,
        createTime: Long,
        status: String = "finished",
        title: String = "Title $id",
    ) = RecentDownloadItem(
        id = id,
        title = title,
        size = 1,
        createTime = createTime,
        status = status,
    )

    @Test
    fun `new tasks come first and cleared tasks are kept`() {
        val previous = listOf(item("b", 200), item("a", 100), item("gone", 50))
        val incoming = listOf(item("c", 300), item("b", 200))

        assertEquals(
            listOf("c", "b", "a", "gone"),
            mergeRecentDownloads(previous, incoming).map { it.id },
        )
    }

    @Test
    fun `incoming copy wins over the cached one`() {
        val previous = (1..10).map { item("old$it", it.toLong()) }
        val incoming = listOf(item("old5", 5L, status = "seeding", title = "Updated"))

        val merged = mergeRecentDownloads(previous, incoming)

        assertEquals(10, merged.size)
        assertEquals("old10", merged.first().id)
        val updated = merged.first { it.id == "old5" }
        assertEquals("Updated", updated.title)
        assertEquals("seeding", updated.status)
    }

    @Test
    fun `the list is capped at the newest ten`() {
        val previous = (1..10).map { item("old$it", it.toLong()) }
        val incoming = listOf(item("new", 11L))

        val merged = mergeRecentDownloads(previous, incoming)

        assertEquals(10, merged.size)
        assertEquals("new", merged.first().id)
        assertTrue(merged.none { it.id == "old1" })
    }

    @Test
    fun `an empty cache keeps only the incoming tasks`() {
        val merged = mergeRecentDownloads(emptyList(), listOf(item("a", 1), item("b", 2)))

        assertEquals(listOf("b", "a"), merged.map { it.id })
        assertFalse(merged.isEmpty())
    }
}
