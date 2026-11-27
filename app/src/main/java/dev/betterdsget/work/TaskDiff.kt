package dev.betterdsget.work

import dev.betterdsget.dsm.api.DsTask

/** Finds tasks that entered a terminal state since the previous poll. */
internal object TaskDiff {

    fun finished(tasks: List<DsTask>, previous: Map<String, String>): List<DsTask> =
        tasks.filter { it.status == "finished" && previous[it.id] != "finished" }

    fun failed(tasks: List<DsTask>, previous: Map<String, String>): List<DsTask> =
        tasks.filter { it.status == "error" && previous[it.id] != "error" }
}
