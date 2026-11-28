package dev.betterdsget.ui.tasks

import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.dsm.api.TaskAdditional
import dev.betterdsget.dsm.api.TaskTransfer
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskSortTest {

    private fun task(id: String, title: String, size: Long, downloaded: Long) = DsTask(
        id = id,
        title = title,
        type = "bt",
        status = "downloading",
        size = size,
        username = "nas",
        additional = TaskAdditional(
            detail = null,
            transfer = TaskTransfer(
                size_downloaded = downloaded,
                size_uploaded = 0,
                speed_download = 0,
                speed_upload = 0,
            ),
        ),
    )

    private val tasks = listOf(
        task("a", "Zebra", 500, 250),
        task("b", "alpha", 100, 100),
        task("c", "Mike", 900, 0),
    )

    @Test
    fun `server order is kept as is`() {
        assertEquals(listOf("a", "b", "c"), tasks.sortedFor(TaskSort.DEFAULT, true).map { it.id })
        assertEquals(listOf("a", "b", "c"), tasks.sortedFor(TaskSort.DEFAULT, false).map { it.id })
    }

    @Test
    fun `name sorts case insensitively both ways`() {
        assertEquals(listOf("b", "c", "a"), tasks.sortedFor(TaskSort.NAME, true).map { it.id })
        assertEquals(listOf("a", "c", "b"), tasks.sortedFor(TaskSort.NAME, false).map { it.id })
    }

    @Test
    fun `size and progress sort numerically`() {
        assertEquals(listOf("b", "a", "c"), tasks.sortedFor(TaskSort.SIZE, true).map { it.id })
        assertEquals(listOf("c", "a", "b"), tasks.sortedFor(TaskSort.PROGRESS, true).map { it.id })
        assertEquals(listOf("b", "a", "c"), tasks.sortedFor(TaskSort.PROGRESS, false).map { it.id })
    }
}
