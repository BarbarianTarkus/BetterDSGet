package dev.betterdsget.ui.login

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import dev.betterdsget.BetterDSGetApplication
import dev.betterdsget.R
import dev.betterdsget.data.Profile
import dev.betterdsget.dsm.SynoAddressParser
import dev.betterdsget.ui.components.IconBadge
import dev.betterdsget.ui.components.StatusPill
import dev.betterdsget.ui.icons.AppIcons
import dev.betterdsget.ui.theme.LocalExtendedColors
import kotlinx.serialization.Serializable

@Serializable
data object LoginKey : NavKey

@Composable
fun LoginScreen(onLoggedIn: () -> Unit) {
    val app = LocalContext.current.applicationContext as BetterDSGetApplication
    val viewModel: LoginViewModel = viewModel {
        LoginViewModel(
            repository = app.container.dsmRepository,
            store = app.container.profileStore,
            deviceName = "${Build.MODEL} - BetterDSGet",
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    var finding by remember { mutableStateOf(false) }
    val profiles by app.container.profileStore.profiles.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(state.done) {
        if (state.done) {
            // Consume the flag so signing in again after a sign-out navigates too.
            viewModel.edit { it.copy(done = false) }
            onLoggedIn()
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LoginHero()

            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.step == LoginStep.Server && profiles.isNotEmpty()) {
                    SavedProfiles(
                        profiles = profiles,
                        selectedAccount = state.account,
                        selectedAddress = state.address,
                        onSelect = viewModel::selectProfile,
                        onAdd = viewModel::startNewProfile,
                    )
                }

                WizardSteps(step = state.step)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (state.step) {
                            LoginStep.Server -> ServerStep(
                                state = state,
                                onEdit = viewModel::edit,
                                onFindNas = { finding = true },
                                onTest = viewModel::testServer,
                                onContinueAnyway = viewModel::continueAnyway,
                            )

                            LoginStep.Account -> AccountStep(
                                state = state,
                                focusManager = focusManager,
                                onEdit = viewModel::edit,
                                onChangeServer = viewModel::backToServer,
                                onSubmit = viewModel::submit,
                            )
                        }
                    }
                }

                LoginFooter()
            }
        }
    }

    if (finding) {
        FindNasDialog(
            discovery = app.container.nasDiscovery,
            onDismiss = { finding = false },
            onPick = { nas ->
                viewModel.edit {
                    it.copy(address = nas.address, secure = nas.secure ?: it.secure)
                }
                finding = false
            },
        )
    }
}

@Composable
private fun LoginHero() {
    Column(
        modifier = Modifier.widthIn(max = 480.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(68.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.onPrimaryContainer),
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.onPrimaryContainer),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "↓",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WizardSteps(step: LoginStep) {
    val account = step == LoginStep.Account
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StepChip(number = 1, label = stringResource(R.string.login_step_server), active = !account, done = account)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        StepChip(number = 2, label = stringResource(R.string.login_step_account), active = account, done = false)
    }
}

@Composable
private fun StepChip(number: Int, label: String, active: Boolean, done: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    if (active || done) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(
                    text = "$number",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active || done) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SavedProfiles(
    profiles: List<Profile>,
    selectedAccount: String,
    selectedAddress: String,
    onSelect: (Profile) -> Unit,
    onAdd: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.login_saved_profiles),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.login_saved_profiles_count,
                        profiles.size,
                        profiles.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onAdd) {
                Text(stringResource(R.string.login_add_nas))
            }
        }
        profiles.forEach { profile ->
            SavedProfileCard(
                profile = profile,
                selected = profile.account == selectedAccount && profile.address == selectedAddress,
                onClick = { onSelect(profile) },
            )
        }
    }
}

@Composable
private fun ServerStep(
    state: LoginUiState,
    onEdit: ((LoginUiState) -> LoginUiState) -> Unit,
    onFindNas: () -> Unit,
    onTest: () -> Unit,
    onContinueAnyway: () -> Unit,
) {
    val address = remember(state.address, state.secure) {
        SynoAddressParser.parse(state.address, state.secure)
    }
    val check = state.check

    Text(
        text = stringResource(R.string.login_protocol),
        style = MaterialTheme.typography.labelLarge,
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !address.secure,
            onClick = { onEdit { it.withProtocol(false) } },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        ) {
            Text(stringResource(R.string.login_http))
        }
        SegmentedButton(
            selected = address.secure,
            onClick = { onEdit { it.withProtocol(true) } },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        ) {
            Text(stringResource(R.string.login_https))
        }
    }
    Text(
        text = stringResource(if (address.secure) R.string.login_https_hint else R.string.login_http_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedTextField(
        value = state.address,
        onValueChange = { value -> onEdit { it.withAddress(value) } },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        label = { Text(stringResource(R.string.login_address)) },
        supportingText = { Text(stringResource(R.string.login_address_hint)) },
        singleLine = true,
        isError = check is ServerCheck.Failed && check.message == R.string.login_error_address,
        trailingIcon = if (state.address.isNotBlank()) {
            {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onTest() }),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(onClick = onFindNas) {
            Icon(
                imageVector = AppIcons.Search,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(18.dp),
            )
            Text(stringResource(R.string.login_find_nas))
        }
    }

    if (state.address.isNotBlank() && address.host.isNotBlank()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = AppIcons.Public,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.login_endpoint, address.baseUrl),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (check is ServerCheck.Failed) {
        ErrorSurface(message = check.message, errorCode = check.errorCode)
    }

    Button(
        onClick = onTest,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = CircleShape,
        enabled = state.canTest,
    ) {
        if (check is ServerCheck.Checking) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.login_testing),
                style = MaterialTheme.typography.titleMedium,
            )
        } else {
            Text(
                text = stringResource(R.string.login_test),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.size(8.dp))
            Icon(
                imageVector = AppIcons.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }

    if (check is ServerCheck.Failed) {
        TextButton(
            onClick = onContinueAnyway,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.login_continue_anyway))
        }
    }
}

@Composable
private fun AccountStep(
    state: LoginUiState,
    focusManager: androidx.compose.ui.focus.FocusManager,
    onEdit: ((LoginUiState) -> LoginUiState) -> Unit,
    onChangeServer: () -> Unit,
    onSubmit: () -> Unit,
) {
    val extended = LocalExtendedColors.current
    val verified = state.check !is ServerCheck.Failed

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (verified) extended.successContainer else extended.warningContainer,
        contentColor = if (verified) extended.onSuccessContainer else extended.onWarningContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (verified) AppIcons.Check else AppIcons.Warning,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (verified) R.string.login_connected else R.string.login_not_verified,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = state.endpoint,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(
                onClick = onChangeServer,
                colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
            ) {
                Text(stringResource(R.string.login_change_server))
            }
        }
    }

    OutlinedTextField(
        value = state.account,
        onValueChange = { value -> onEdit { it.copy(account = value) } },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        leadingIcon = {
            Icon(
                imageVector = AppIcons.Person,
                contentDescription = null,
            )
        },
        label = { Text(stringResource(R.string.login_account)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Next) },
        ),
    )

    var passwordVisible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = state.password,
        onValueChange = { value -> onEdit { it.copy(password = value) } },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        leadingIcon = {
            Icon(
                imageVector = AppIcons.Lock,
                contentDescription = null,
            )
        },
        label = { Text(stringResource(R.string.login_password)) },
        singleLine = true,
        visualTransformation = if (passwordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            TextButton(onClick = { passwordVisible = !passwordVisible }) {
                Text(
                    stringResource(
                        if (passwordVisible) {
                            R.string.login_hide_password
                        } else {
                            R.string.login_show_password
                        },
                    ),
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = if (state.otpRequired) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Next) },
            onDone = { onSubmit() },
        ),
    )

    if (state.otpRequired) {
        OutlinedTextField(
            value = state.otp,
            onValueChange = { value -> onEdit { it.copy(otp = value) } },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            label = { Text(stringResource(R.string.login_otp)) },
            supportingText = { Text(stringResource(R.string.login_otp_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { onSubmit() },
            ),
        )
    }

    ToggleRow(
        title = stringResource(R.string.login_remember_password),
        hint = stringResource(R.string.login_remember_password_hint),
        checked = state.rememberPassword,
        onCheckedChange = { value -> onEdit { it.copy(rememberPassword = value) } },
    )

    ToggleRow(
        title = stringResource(R.string.login_trust_device),
        hint = stringResource(R.string.login_trust_device_hint),
        checked = state.trustDevice,
        onCheckedChange = { value -> onEdit { it.copy(trustDevice = value) } },
    )

    state.error?.let { message ->
        ErrorSurface(message = message, errorCode = state.errorCode)
    }

    Button(
        onClick = onSubmit,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = CircleShape,
        enabled = state.canSubmit,
    ) {
        if (state.busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text(
                text = stringResource(R.string.login_sign_in),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.size(8.dp))
            Icon(
                imageVector = AppIcons.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }

    TextButton(
        onClick = {
            onEdit {
                it.copy(account = "", password = "", otp = "", otpRequired = false)
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.login_another_account))
    }
}

@Composable
private fun ErrorSurface(@StringRes message: Int, errorCode: Int?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text = errorCode
                ?.let { stringResource(message, it) }
                ?: stringResource(message),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun LoginFooter() {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.Lock,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.login_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SavedProfileCard(profile: Profile, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(24.dp),
            ),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(icon = AppIcons.Dns)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(text = profile.account, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = profile.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (profile.deviceId != null) {
                StatusPill(text = stringResource(R.string.login_profile_trusted))
            }
            if (selected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = stringResource(R.string.login_profile_selected),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    hint: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
