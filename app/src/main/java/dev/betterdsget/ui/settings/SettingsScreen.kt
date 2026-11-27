package dev.betterdsget.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.betterdsget.R
import dev.betterdsget.data.Profile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: Profile?,
    onServerSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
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
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.settings_sign_out))
                }
            }
        }
    }
}
