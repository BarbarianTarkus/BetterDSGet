package dev.betterdsget.ui.login

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.betterdsget.R
import dev.betterdsget.data.DiscoveredNas
import dev.betterdsget.data.NasDiscovery
import kotlinx.coroutines.flow.flowOf

@Composable
fun FindNasDialog(
    discovery: NasDiscovery?,
    onDismiss: () -> Unit,
    onPick: (DiscoveredNas) -> Unit,
) {
    val found by remember(discovery) { discovery?.discover() ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.login_find_nas)) },
        text = {
            if (found.isEmpty()) {
                Text(
                    text = stringResource(R.string.login_find_nas_none),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(found, key = { it.address }) { nas ->
                        ListItem(
                            headlineContent = { Text(nas.name) },
                            supportingContent = { Text(nas.address) },
                            modifier = Modifier.clickable { onPick(nas) },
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
