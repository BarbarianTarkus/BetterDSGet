package dev.betterdsget.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.betterdsget.R
import dev.betterdsget.dsm.api.DsConfig
import dev.betterdsget.dsm.api.DsSchedule
import dev.betterdsget.ui.tasks.FolderPickerDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSettingsScreen(viewModel: ServerSettingsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.settings_server_title)) })
        },
    ) { innerPadding ->
        val config = state.config
        if (state.loading || config == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (state.loading) {
                    CircularProgressIndicator()
                } else {
                    Text(stringResource(state.error ?: R.string.login_error_server))
                }
            }
            return@Scaffold
        }

        var draft by remember(config) { mutableStateOf(config) }
        var scheduleDraft by remember(state.schedule) { mutableStateOf(state.schedule ?: DsSchedule()) }
        var picking by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.info?.version_string?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(R.string.settings_ds_version, it), style = MaterialTheme.typography.bodyMedium)
            }

            Text(stringResource(R.string.settings_speed_limits), style = MaterialTheme.typography.titleSmall)
            SpeedField(R.string.settings_bt_down, draft.bt_max_download) {
                draft = draft.copy(bt_max_download = it)
            }
            SpeedField(R.string.settings_bt_up, draft.bt_max_upload) {
                draft = draft.copy(bt_max_upload = it)
            }
            SpeedField(R.string.settings_http_down, draft.http_max_download) {
                draft = draft.copy(http_max_download = it)
            }
            SpeedField(R.string.settings_ftp_down, draft.ftp_max_download) {
                draft = draft.copy(ftp_max_download = it)
            }
            SpeedField(R.string.settings_nzb_down, draft.nzb_max_download) {
                draft = draft.copy(nzb_max_download = it)
            }
            SpeedField(R.string.settings_emule_down, draft.emule_max_download) {
                draft = draft.copy(emule_max_download = it)
            }
            SpeedField(R.string.settings_emule_up, draft.emule_max_upload) {
                draft = draft.copy(emule_max_upload = it)
            }

            HorizontalDivider()

            OutlinedTextField(
                value = draft.default_destination.orEmpty(),
                onValueChange = { draft = draft.copy(default_destination = it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_destination)) },
                supportingText = { Text(stringResource(R.string.settings_destination_hint)) },
                singleLine = true,
            )

            OutlinedTextField(
                value = draft.emule_default_destination.orEmpty(),
                onValueChange = { draft = draft.copy(emule_default_destination = it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_emule_destination)) },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { picking = true }) {
                        Icon(Icons.Filled.List, contentDescription = stringResource(R.string.settings_emule_destination))
                    }
                },
            )

            if (picking) {
                FolderPickerDialog(
                    startPath = draft.emule_default_destination.orEmpty().ifBlank { "/" },
                    load = { viewModel.folders(it) },
                    onDismiss = { picking = false },
                    onPick = { picked ->
                        draft = draft.copy(emule_default_destination = picked)
                        picking = false
                    },
                )
            }

            HorizontalDivider()

            SwitchRow(
                label = stringResource(R.string.settings_schedule_enabled),
                checked = scheduleDraft.enabled,
                onCheckedChange = { scheduleDraft = scheduleDraft.copy(enabled = it) },
            )
            SwitchRow(
                label = stringResource(R.string.settings_emule_enabled),
                checked = scheduleDraft.emule_enabled,
                onCheckedChange = { scheduleDraft = scheduleDraft.copy(emule_enabled = it) },
            )

            Button(
                onClick = { viewModel.save(draft, scheduleDraft) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.saving,
            ) {
                Text(stringResource(R.string.settings_save))
            }

            if (state.saved) {
                Text(stringResource(R.string.settings_saved), color = MaterialTheme.colorScheme.primary)
            }
            state.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun SpeedField(label: Int, value: Int, onChange: (Int) -> Unit) {
    OutlinedTextField(
        value = if (value == 0) "" else value.toString(),
        onValueChange = { text -> onChange(text.filter { it.isDigit() }.toIntOrNull() ?: 0) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        placeholder = { Text(stringResource(R.string.settings_unlimited)) },
        supportingText = { Text(stringResource(R.string.settings_kbps)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
