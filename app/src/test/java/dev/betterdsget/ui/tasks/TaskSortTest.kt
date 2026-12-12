package dev.betterdsget.ui.tasks

import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.dsm.api.TaskAdditional
import dev.betterdsget.dsm.api.TaskDetail
import dev.betterdsget.dsm.api.TaskTransfer
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskSortTest {

    private fun task(
        id: String,
        title: String,
        size: Long,
        downloaded: Long,
        createTime: Long = 0L,
    ) = DsTask(
        id = id,
        title = title,
        type = "bt",
        status = "downloading",
        size = size,
        username = "nas",
        additional = TaskAdditional(
            detail = TaskDetail(create_time = createTime),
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

    @Test
    fun `date sorts by added time both ways`() {
        val dated = listOf(
            task("old", "Old", 10, 0, createTime = 1_000),
            task("new", "New", 10, 0, createTime = 3_000),
            task("mid", "Mid", 10, 0, createTime = 2_000),
        )
        assertEquals(listOf("old", "mid", "new"), dated.sortedFor(TaskSort.DATE, true).map { it.id })
        assertEquals(listOf("new", "mid", "old"), dated.sortedFor(TaskSort.DATE, false).map { it.id })
    }

    @Test
    fun `title search matches ignoring case and empty query matches all`() {
        assertEquals(listOf("a", "b"), tasks.filter { it.matches("a") }.map { it.id })
        assertEquals(listOf("c"), tasks.filter { it.matches("MIKE") }.map { it.id })
        assertEquals(listOf("a"), tasks.filter { it.matches("  zeb ") }.map { it.id })
        assertEquals(tasks.map { it.id }, tasks.filter { it.matches("") }.map { it.id })
    }
}
