package dev.betterdsget.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.betterdsget.R
import dev.betterdsget.data.AppLockStore
import dev.betterdsget.data.AppPreferences
import dev.betterdsget.data.PollInterval
import dev.betterdsget.data.Profile
import dev.betterdsget.ui.components.ScreenHeader
import dev.betterdsget.data.ThemeAccent
import dev.betterdsget.data.ThemeMode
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
    preferences: AppPreferences = AppPreferences(),
    onPollIntervalChange: (PollInterval) -> Unit = {},
    onNotifyCompletedChange: (Boolean) -> Unit = {},
    onNotifyFailedChange: (Boolean) -> Unit = {},
    onHideFinishedInBadgeChange: (Boolean) -> Unit = {},
    onConfirmBeforeDeleteChange: (Boolean) -> Unit = {},
    onOledModeChange: (Boolean) -> Unit = {},
    onThemeAccentChange: (ThemeAccent) -> Unit = {},
    onBrowserHomeUrlChange: (String) -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onBack: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var settingPin by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var pickingPollInterval by remember { mutableStateOf(false) }
    var pickingThemeAccent by remember { mutableStateOf(false) }
    var editingBrowserHome by remember { mutableStateOf(false) }
    var browserHomeDraft by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            ScreenHeader(
                title = stringResource(R.string.nav_settings),
                onBack = onBack,
                actions = {
                    if (profile != null) {
                        TextButton(onClick = onAddProfile) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.settings_add_profile))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (profile != null) {
                // 1. NAS & Server
                SettingsSection(title = stringResource(R.string.settings_server).uppercase()) {
                    SettingsCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            SettingsIconBadge(
                                icon = Icons.Filled.Home,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.address,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = profile.account,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_profile_active),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }

                        SectionDivider()

                        SettingsNavRow(
                            icon = Icons.Filled.Settings,
                            title = stringResource(R.string.settings_server_title),
                            subtitle = stringResource(R.string.settings_speed_limits),
                            onClick = onServerSettings,
                        )
                    }
                }

                // 2. Saved Profiles
                val otherProfiles = if (profiles.size > 1) {
                    profiles.filter { it.id != activeId }
                } else {
                    emptyList()
                }
                SettingsSection(title = stringResource(R.string.settings_profiles).uppercase()) {
                    SettingsCard {
                        otherProfiles.forEachIndexed { index, item ->
                            if (index > 0) SectionDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSwitchProfile(item) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                SettingsIconBadge(icon = Icons.Filled.Person)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.address,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.account,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(onClick = { onRemoveProfile(item) }) {
                                    Text(stringResource(R.string.settings_remove))
                                }
                            }
                        }

                        if (otherProfiles.isNotEmpty()) SectionDivider()

                        SettingsNavRow(
                            icon = Icons.Filled.Add,
                            title = stringResource(R.string.settings_add_profile),
                            onClick = onAddProfile,
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            titleColor = MaterialTheme.colorScheme.primary,
                            trailingTint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // 3. Appearance
                SettingsSection(title = stringResource(R.string.settings_appearance).uppercase()) {
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.settings_theme_mode),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(start = 16.dp, top = 14.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(stringResource(themeModeLabelRes(mode))) },
                                )
                            }
                        }
                        SectionDivider()
                        Text(
                            text = stringResource(R.string.settings_theme_color),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(start = 16.dp, top = 14.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ThemeAccent.entries.forEach { accent ->
                                val selected = preferences.themeAccent == accent
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onThemeAccentChange(accent) }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(accentPreviewColor(accent))
                                            .then(
                                                if (selected) {
                                                    Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    )
                                    Text(
                                        text = stringResource(themeAccentLabelRes(accent)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        SectionDivider()

                        SettingsSwitchRow(
                            icon = Icons.Filled.Settings,
                            title = stringResource(R.string.settings_oled_mode),
                            subtitle = stringResource(R.string.settings_oled_desc),
                            checked = preferences.oledMode,
                            onCheckedChange = onOledModeChange,
                        )
                    }
                }

                // 4. Downloads & Browser
                SettingsSection(title = stringResource(R.string.settings_preferences).uppercase()) {
                    SettingsCard {
                        SettingsNavRow(
                            icon = Icons.Filled.Refresh,
                            title = stringResource(R.string.settings_poll_interval),
                            subtitle = stringResource(pollIntervalLabelRes(preferences.pollInterval)),
                            onClick = { pickingPollInterval = true },
                        )

                        SectionDivider()

                        SettingsSwitchRow(
                            icon = Icons.Filled.Delete,
                            title = stringResource(R.string.settings_confirm_delete),
                            subtitle = stringResource(R.string.settings_confirm_delete_desc),
                            checked = preferences.confirmBeforeDelete,
                            onCheckedChange = onConfirmBeforeDeleteChange,
                        )

                        SectionDivider()

                        SettingsNavRow(
                            icon = Icons.Filled.Home,
                            title = stringResource(R.string.settings_browser_home),
                            subtitle = preferences.browserHomeUrl.ifBlank {
                                stringResource(R.string.settings_browser_home_hint)
                            },
                            onClick = {
                                browserHomeDraft = preferences.browserHomeUrl
                                editingBrowserHome = true
                            },
                        )
                    }
                }

                // 5. Notifications
                SettingsSection(title = stringResource(R.string.settings_notifications).uppercase()) {
                    SettingsCard {
                        SettingsSwitchRow(
                            icon = Icons.Filled.Notifications,
                            title = stringResource(R.string.settings_notify_completed),
                            checked = preferences.notifyCompleted,
                            onCheckedChange = onNotifyCompletedChange,
                        )

                        SectionDivider()

                        SettingsSwitchRow(
                            icon = Icons.Filled.Notifications,
                            title = stringResource(R.string.settings_notify_failed),
                            checked = preferences.notifyFailed,
                            onCheckedChange = onNotifyFailedChange,
                        )

                        SectionDivider()

                        SettingsSwitchRow(
                            icon = Icons.Filled.Notifications,
                            title = stringResource(R.string.settings_hide_finished_badge),
                            checked = preferences.hideFinishedInBadge,
                            onCheckedChange = onHideFinishedInBadgeChange,
                        )
                    }
                }

                // 6. Security
                SettingsSection(title = stringResource(R.string.settings_app_lock).uppercase()) {
                    SettingsCard {
                        SettingsSwitchRow(
                            icon = Icons.Filled.Lock,
                            title = stringResource(R.string.settings_app_lock),
                            subtitle = stringResource(R.string.lock_biometric),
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
                    }
                }

                // 7. About
                val uriHandler = LocalUriHandler.current
                SettingsSection(title = stringResource(R.string.settings_about).uppercase()) {
                    SettingsCard {
                        SettingsNavRow(
                            icon = Icons.Default.Info,
                            title = stringResource(R.string.settings_github_repo),
                            subtitle = stringResource(R.string.settings_github_desc),
                            onClick = {
                                uriHandler.openUri("https://github.com/BarbarianTarkus/BetterDSGet")
                            },
                        )
                    }
                }

                // 8. Sign out
                Button(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.settings_sign_out),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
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

    if (pickingPollInterval) {
        AlertDialog(
            onDismissRequest = { pickingPollInterval = false },
            title = { Text(stringResource(R.string.settings_poll_interval)) },
            text = {
                Column {
                    PollInterval.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPollIntervalChange(option)
                                    pickingPollInterval = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(
                                selected = option == preferences.pollInterval,
                                onClick = {
                                    onPollIntervalChange(option)
                                    pickingPollInterval = false
                                },
                            )
                            Text(
                                text = stringResource(pollIntervalLabelRes(option)),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingPollInterval = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (pickingThemeAccent) {
        AlertDialog(
            onDismissRequest = { pickingThemeAccent = false },
            title = { Text(stringResource(R.string.settings_theme_color)) },
            text = {
                Column {
                    ThemeAccent.entries.forEach { accent ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onThemeAccentChange(accent)
                                    pickingThemeAccent = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(
                                selected = accent == preferences.themeAccent,
                                onClick = {
                                    onThemeAccentChange(accent)
                                    pickingThemeAccent = false
                                },
                            )
                            Text(
                                text = stringResource(themeAccentLabelRes(accent)),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingThemeAccent = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (editingBrowserHome) {
        AlertDialog(
            onDismissRequest = { editingBrowserHome = false },
            title = { Text(stringResource(R.string.settings_browser_home)) },
            text = {
                OutlinedTextField(
                    value = browserHomeDraft,
                    onValueChange = { browserHomeDraft = it },
                    placeholder = { Text(stringResource(R.string.settings_browser_home_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onBrowserHomeUrlChange(browserHomeDraft.trim())
                        editingBrowserHome = false
                    },
                ) { Text(stringResource(R.string.settings_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editingBrowserHome = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = iconTint,
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    iconContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    titleColor: Color = Color.Unspecified,
    trailingTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SettingsIconBadge(
            icon = icon,
            containerColor = iconContainerColor,
            iconTint = iconTint,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = trailingTint,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SettingsIconBadge(icon = icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@StringRes
private fun pollIntervalLabelRes(interval: PollInterval): Int = when (interval) {
    PollInterval.FAST_3S -> R.string.settings_poll_3s
    PollInterval.NORMAL_5S -> R.string.settings_poll_5s
    PollInterval.SLOW_15S -> R.string.settings_poll_15s
    PollInterval.MANUAL -> R.string.settings_poll_manual
}

@StringRes
private fun accentPreviewColor(accent: ThemeAccent): Color = when (accent) {
    ThemeAccent.DYNAMIC -> Color(0xFF2B6A54)
    ThemeAccent.SAGE -> Color(0xFF2B6A54)
    ThemeAccent.LAVENDER -> Color(0xFF6750A4)
    ThemeAccent.BLUE -> Color(0xFF0061A4)
    ThemeAccent.AMBER -> Color(0xFF855300)
}

@StringRes
private fun themeModeLabelRes(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

@StringRes
private fun themeAccentLabelRes(accent: ThemeAccent): Int = when (accent) {
    ThemeAccent.DYNAMIC -> R.string.settings_theme_dynamic
    ThemeAccent.SAGE -> R.string.settings_theme_sage
    ThemeAccent.LAVENDER -> R.string.settings_theme_lavender
    ThemeAccent.BLUE -> R.string.settings_theme_blue
    ThemeAccent.AMBER -> R.string.settings_theme_amber
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

private const val MIN_PIN = 4
