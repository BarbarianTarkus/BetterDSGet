package dev.betterdsget.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.betterdsget.R
import dev.betterdsget.data.AppLockStore
import dev.betterdsget.data.Profile
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: Profile?,
    profiles: List<Profile>,
    activeId: String?,
    lockEnabled: Boolean,
    lock: AppLockStore,
    onServerSettings: () -> Unit,
    onSwitchProfile: (Profile) -> Unit,
    onAddProfile: () -> Unit,
    onRemoveProfile: (Profile) -> Unit,
    onSignOut: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var settingPin by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_settings)) }) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (profile != null) {
                ListItem(
                    headlineContent = { Text(profile.address) },
                    supportingContent = {
                        Text(profile.account, style = MaterialTheme.typography.bodyMedium)
                    },
                    overlineContent = { Text(stringResource(R.string.settings_server)) },
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_server_title)) },
                    supportingContent = { Text(stringResource(R.string.settings_speed_limits)) },
                    modifier = Modifier.clickable(onClick = onServerSettings),
                )
                HorizontalDivider()
                ListItem(
                    overlineContent = { Text(stringResource(R.string.settings_profiles)) },
                    headlineContent = { Text(stringResource(R.string.settings_add_profile)) },
                    modifier = Modifier.clickable(onClick = onAddProfile),
                )
                profiles.forEach { item ->
                    if (item.id == activeId) {
                        ListItem(
                            headlineContent = { Text(item.address) },
                            supportingContent = {
                                Text(
                                    item.account + " \u00B7 " + stringResource(R.string.settings_profile_active),
                                )
                            },
                        )
                    } else {
                        ListItem(
                            headlineContent = { Text(item.address) },
                            supportingContent = { Text(item.account) },
                            modifier = Modifier.clickable { onSwitchProfile(item) },
                            trailingContent = {
                                TextButton(onClick = { onRemoveProfile(item) }) {
                                    Text(stringResource(R.string.settings_remove))
                                }
                            },
                        )
                    }
                }
                HorizontalDivider()
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_app_lock)) },
                    trailingContent = {
                        Switch(
                            checked = lockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    pin = ""
                                    settingPin = true
                                } else {
                                    scope.launch { lock.disable() }
                                }
                            },
                        )
                    },
                )
                HorizontalDivider()
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.settings_sign_out))
                }
            }
        }
    }

    if (settingPin) {
        AlertDialog(
            onDismissRequest = { settingPin = false },
            title = { Text(stringResource(R.string.lock_set_pin)) },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.lock_pin)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = pin.length >= MIN_PIN,
                    onClick = {
                        scope.launch { lock.setPin(pin) }
                        settingPin = false
                    },
                ) { Text(stringResource(R.string.settings_save)) }
            },
            dismissButton = {
                TextButton(onClick = { settingPin = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private const val MIN_PIN = 4
