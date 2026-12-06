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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.net.ssl.SSLException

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
) {
    val canSubmit: Boolean
        get() = !busy &&
            address.isNotBlank() &&
            account.isNotBlank() &&
            password.isNotEmpty() &&
            (!otpRequired || otp.isNotBlank())
}

class LoginViewModel(
    private val repository: DsmRepository,
    private val store: ProfileStore,
    private val deviceName: String,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private var saved: Profile? = null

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

    fun edit(block: (LoginUiState) -> LoginUiState) = _state.update(block)

    fun selectProfile(profile: Profile) {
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
            )
        }
    }

    fun startNewProfile() {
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
