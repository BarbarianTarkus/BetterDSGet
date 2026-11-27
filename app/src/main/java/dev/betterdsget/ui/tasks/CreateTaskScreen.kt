package dev.betterdsget.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.R
import dev.betterdsget.data.NotSignedInException
import dev.betterdsget.dsm.DsmException
import kotlinx.serialization.Serializable

@Serializable
data object CreateTaskKey : NavKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTaskScreen(viewModel: TasksViewModel, onDone: () -> Unit) {
    var urls by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (busy || urls.isBlank()) return
        busy = true
        error = null
        val list = urls.lines().map { it.trim() }.filter { it.isNotEmpty() }
        viewModel.create(list, destination) { failure ->
            busy = false
            when {
                failure == null -> onDone()
                failure is DsmException -> error = "The NAS rejected the request (code ${failure.code})"
                failure is NotSignedInException -> onDone()
                else -> error = "Cannot reach the NAS"
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.task_new)) }) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = urls,
                onValueChange = { urls = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.task_new_urls)) },
                supportingText = { Text(stringResource(R.string.task_new_urls_hint)) },
                minLines = 4,
            )
            OutlinedTextField(
                value = destination,
                onValueChange = { destination = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.task_new_destination)) },
                supportingText = { Text(stringResource(R.string.task_new_destination_hint)) },
                singleLine = true,
            )
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = ::submit,
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy && urls.isNotBlank(),
            ) {
                Text(stringResource(R.string.task_new_add))
            }
        }
    }
}
