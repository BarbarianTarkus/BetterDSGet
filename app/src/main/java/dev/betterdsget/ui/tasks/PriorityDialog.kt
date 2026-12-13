package dev.betterdsget.ui.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.betterdsget.R
import dev.betterdsget.dsm.api.DsTask
import dev.betterdsget.ui.previews.PreviewLightDark
import dev.betterdsget.ui.previews.PreviewSurface

/** Priorities DSM accepts on a task edit, most urgent first. */
private val PRIORITIES = listOf(
    "high" to R.string.priority_high,
    "normal" to R.string.priority_normal,
    "low" to R.string.priority_low,
    "auto" to R.string.priority_auto,
    "skip" to R.string.priority_skip,
)

internal fun DsTask.priority(): String =
    additional?.detail?.priority.orEmpty().ifBlank { "normal" }

@Composable
internal fun priorityLabel(priority: String): String =
    stringResource(PRIORITIES.firstOrNull { it.first == priority }?.second ?: R.string.priority_normal)

@Composable
internal fun PriorityDialog(
    current: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.task_priority)) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                PRIORITIES.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = value == current, onClick = { onPick(value) })
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == current, onClick = { onPick(value) })
                        Text(
                            text = stringResource(label),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@PreviewLightDark
@Composable
private fun PriorityDialogPreview() {
    PreviewSurface {
        PriorityDialog(current = "high", onDismiss = {}, onPick = {})
    }
}
