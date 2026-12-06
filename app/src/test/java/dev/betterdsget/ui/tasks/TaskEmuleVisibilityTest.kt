package dev.betterdsget.ui.tasks

import dev.betterdsget.dsm.api.DsTask
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskEmuleVisibilityTest {

    private val tasks = listOf(
        DsTask(id = "bt", type = "bt", status = "downloading"),
        DsTask(id = "emule", type = "emule", status = "downloading"),
    )

    @Test
    fun `emule tasks are hidden by default`() {
        assertEquals(
            listOf("bt"),
            tasks.withoutHiddenEmule(TaskFilter.ALL, showEmule = false).map { it.id },
        )
    }

    @Test
    fun `emule tasks are shown when enabled`() {
        assertEquals(
            listOf("bt", "emule"),
            tasks.withoutHiddenEmule(TaskFilter.ALL, showEmule = true).map { it.id },
        )
    }

    @Test
    fun `the emule filter always shows emule tasks`() {
        assertEquals(
            listOf("bt", "emule"),
            tasks.withoutHiddenEmule(TaskFilter.EMULE, showEmule = false).map { it.id },
        )
    }
}
