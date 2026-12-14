package dev.betterdsget.ui.login

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.betterdsget.R
import dev.betterdsget.data.DsmRepository
import dev.betterdsget.data.Profile
import dev.betterdsget.data.ProfileStore
import dev.betterdsget.dsm.DownloadStationMissingException
import dev.betterdsget.dsm.DsmException
import dev.betterdsget.dsm.SynoAddressParser
import dev.betterdsget.dsm.net.CertificateChangedException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.net.ssl.SSLException

/** Wizard page: reach the NAS first, then sign in. */
enum class LoginStep { Server, Account }

/** Result of the connection check on the server page. */
sealed interface ServerCheck {
    data object Idle : ServerCheck
    data object Checking : ServerCheck
    data class Failed(@StringRes val message: Int, val errorCode: Int? = null) : ServerCheck
}

data class LoginUiState(
    val address: String = "",
    val secure: Boolean = true,
    val account: String = "",
    val password: String = "",
    val rememberPassword: Boolean = false,
    val trustDevice: Boolean = true,
    val otp: String = "",
    val otpRequired: Boolean = false,
    val busy: Boolean = false,
    @StringRes val error: Int? = null,
    val errorCode: Int? = null,
    val done: Boolean = false,
    val step: LoginStep = LoginStep.Server,
    val check: ServerCheck = ServerCheck.Idle,
) {
    val canSubmit: Boolean
        get() = !busy &&
            address.isNotBlank() &&
            account.isNotBlank() &&
            password.isNotEmpty() &&
            (!otpRequired || otp.isNotBlank())

    val canTest: Boolean
        get() = address.isNotBlank() && check != ServerCheck.Checking

    /** The server the account page will sign in to. */
    val endpoint: String
        get() = SynoAddressParser.parse(address, secure).baseUrl
}

/**
 * Applies [block], dropping the connection result when the server target changed:
 * a new address or protocol has to be tested again.
 */
fun LoginUiState.withServerEdit(block: (LoginUiState) -> LoginUiState): LoginUiState {
    val next = block(this)
    return if (next.address != address || next.secure != secure) {
        next.copy(check = ServerCheck.Idle, error = null, errorCode = null)
    } else {
        next
    }
}

class LoginViewModel(
    private val repository: DsmRepository,
    private val store: ProfileStore,
    private val deviceName: String,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private var saved: Profile? = null
    private var testJob: Job? = null

    init {
        viewModelScope.launch {
            store.profiles.first().lastOrNull()?.let { profile ->
                saved = profile
                _state.update {
                    it.copy(
                        address = profile.address,
                        secure = profile.secure,
                        account = profile.account,
                        password = profile.password.orEmpty(),
                        rememberPassword = profile.password != null,
                    )
                }
            }
        }
    }

    fun edit(block: (LoginUiState) -> LoginUiState) {
        val before = _state.value
        _state.update { it.withServerEdit(block) }
        val after = _state.value
        if (after.address != before.address || after.secure != before.secure) {
            testJob?.cancel()
        }
    }

    fun selectProfile(profile: Profile) {
        testJob?.cancel()
        saved = profile
        _state.update {
            it.copy(
                address = profile.address,
                secure = profile.secure,
                account = profile.account,
                password = profile.password.orEmpty(),
                rememberPassword = profile.password != null,
                otp = "",
                otpRequired = false,
                error = null,
                errorCode = null,
                done = false,
                step = LoginStep.Server,
                check = ServerCheck.Idle,
            )
        }
    }

    fun startNewProfile() {
        testJob?.cancel()
        saved = null
        _state.update {
            it.copy(
                address = "",
                account = "",
                password = "",
                otp = "",
                otpRequired = false,
                error = null,
                errorCode = null,
                step = LoginStep.Server,
                check = ServerCheck.Idle,
            )
        }
    }

    /** Probes the typed server without signing in; success moves on to the account page. */
    fun testServer() {
        val current = _state.value
        if (!current.canTest) return

        val address = SynoAddressParser.parse(current.address, current.secure)
        if (address.host.isBlank()) {
            _state.update { it.copy(check = ServerCheck.Failed(R.string.login_error_address)) }
            return
        }

        val target = current.address.trim() to current.secure
        _state.update { it.copy(check = ServerCheck.Checking) }
        testJob = viewModelScope.launch {
            try {
                repository.testConnection(address)
                _state.update {
                    if (it.address.trim() to it.secure == target) {
                        it.copy(step = LoginStep.Account, check = ServerCheck.Idle)
                    } else {
                        it.copy(check = ServerCheck.Idle)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    if (it.address.trim() to it.secure == target) {
                        it.copy(check = ServerCheck.Failed(e.toMessage(), e.toErrorCode()))
                    } else {
                        it.copy(check = ServerCheck.Idle)
                    }
                }
            }
        }
    }

    /** Signs in without a passing check; the account page then shows the server as unverified. */
    fun continueAnyway() {
        _state.update {
            if (it.check is ServerCheck.Failed) it.copy(step = LoginStep.Account) else it
        }
    }

    fun backToServer() {
        _state.update {
            it.copy(
                step = LoginStep.Server,
                check = ServerCheck.Idle,
                error = null,
                errorCode = null,
            )
        }
    }

    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return

        val address = SynoAddressParser.parse(current.address, current.secure)
        if (address.host.isBlank()) {
            _state.update { it.copy(error = R.string.login_error_address) }
            return
        }

        _state.update { it.copy(busy = true, error = null, errorCode = null) }
        viewModelScope.launch {
            try {
                val did = repository.connect(
                    address = address,
                    account = current.account.trim(),
                    password = current.password,
                    otp = current.otp.takeIf { current.otpRequired },
                    trustDevice = current.trustDevice,
                    deviceId = saved?.deviceId,
                    deviceName = deviceName,
                )
                store.save(
                    Profile(
                        address = current.address.trim(),
                        secure = current.secure,
                        account = current.account.trim(),
                        password = current.password.takeIf { current.rememberPassword },
                        deviceId = did ?: saved?.deviceId,
                        sid = repository.current()?.sessionId,
                    ),
                )
                _state.update { it.copy(busy = false, done = true) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        busy = false,
                        otpRequired = it.otpRequired || e.isOtpRequired(),
                        error = e.toMessage(),
                        errorCode = e.toErrorCode(),
                    )
                }
            }
        }
    }

    private fun Exception.isOtpRequired(): Boolean =
        this is DsmException && code in OTP_CODES

    private fun Exception.toErrorCode(): Int? =
        (this as? DsmException)?.code?.takeIf { it !in MAPPED_CODES }

    private fun Exception.toMessage(): Int {
        if (generateSequence(this as Throwable) { it.cause }.any { it is CertificateChangedException }) {
            return R.string.login_error_certificate
        }
        return when (this) {
            is DownloadStationMissingException -> R.string.login_error_no_download_station
            is DsmException -> when (code) {
                DsmException.AUTH_INVALID_CREDENTIALS -> R.string.login_error_credentials
                DsmException.AUTH_ACCOUNT_DISABLED -> R.string.login_error_account_disabled
                DsmException.AUTH_NO_PERMISSION -> R.string.login_error_no_permission
                DsmException.AUTH_OTP_REQUIRED -> R.string.login_error_otp_required
                DsmException.AUTH_OTP_INVALID -> R.string.login_error_otp_invalid
                DsmException.AUTH_OTP_ENFORCED -> R.string.login_error_otp_enforced
                DsmException.AUTH_TOO_MANY_ATTEMPTS -> R.string.login_error_too_many_attempts
                DsmException.AUTH_PASSWORD_EXPIRED,
                DsmException.AUTH_MUST_CHANGE_PASSWORD,
                -> R.string.login_error_password_expired

                DsmException.AUTH_ACCOUNT_LOCKED -> R.string.login_error_account_locked
                DsmException.AUTH_BLOCKED -> R.string.login_error_blocked
                else -> R.string.login_error_server_code
            }

            is SSLException -> R.string.login_error_secure
            is IOException -> R.string.login_error_network
            else -> R.string.login_error_server
        }
    }

    private companion object {
        val OTP_CODES = setOf(DsmException.AUTH_OTP_REQUIRED, DsmException.AUTH_OTP_ENFORCED)
        val MAPPED_CODES = setOf(
            DsmException.AUTH_INVALID_CREDENTIALS,
            DsmException.AUTH_ACCOUNT_DISABLED,
            DsmException.AUTH_NO_PERMISSION,
            DsmException.AUTH_OTP_REQUIRED,
            DsmException.AUTH_OTP_INVALID,
            DsmException.AUTH_OTP_ENFORCED,
            DsmException.AUTH_TOO_MANY_ATTEMPTS,
            DsmException.AUTH_PASSWORD_EXPIRED,
            DsmException.AUTH_MUST_CHANGE_PASSWORD,
            DsmException.AUTH_ACCOUNT_LOCKED,
        )
    }
}
