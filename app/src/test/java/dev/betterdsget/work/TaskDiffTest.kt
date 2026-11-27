package dev.betterdsget.work

import dev.betterdsget.dsm.api.DsTask
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskDiffTest {

    private fun task(id: String, status: String) = DsTask(id = id, title = id, status = status)

    @Test
    fun `only tasks that changed to a terminal state are reported`() {
        val tasks = listOf(
            task("a", "finished"),
            task("b", "finished"),
            task("c", "error"),
            task("d", "downloading"),
        )
        val previous = mapOf("a" to "downloading", "b" to "finished", "c" to "downloading", "d" to "downloading")

        assertEquals(listOf("a"), TaskDiff.finished(tasks, previous).map { it.id })
        assertEquals(listOf("c"), TaskDiff.failed(tasks, previous).map { it.id })
    }

    @Test
    fun `a task first seen as finished is reported`() {
        val tasks = listOf(task("a", "finished"))

        assertEquals(listOf("a"), TaskDiff.finished(tasks, emptyMap()).map { it.id })
        assertEquals(emptyList<DsTask>(), TaskDiff.failed(tasks, emptyMap()))
    }
}
