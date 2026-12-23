package dev.betterdsget.ui

import androidx.annotation.StringRes
import dev.betterdsget.R
import dev.betterdsget.dsm.DsmException
import java.io.IOException

/** A user-facing message and, when the message has a `%1$d` placeholder, the DSM code. */
data class ErrorMessage(@StringRes val res: Int, val code: Int? = null)

fun Throwable.toErrorMessage(): ErrorMessage = when (this) {
    is DsmException -> dsmErrorMessage(code)
    is IOException -> ErrorMessage(R.string.login_error_network)
    else -> ErrorMessage(R.string.login_error_server)
}

/** Maps a `SYNO.DownloadStation.*` error code to the message the original DS get showed. */
fun dsmErrorMessage(code: Int): ErrorMessage {
    val res = dsmErrorRes(code)
    return ErrorMessage(res, code.takeIf { res == R.string.login_error_server_code })
}

@StringRes
fun dsmErrorRes(code: Int): Int = when (code) {
    101, 102, 103, 104 -> R.string.error_dsm_unsupported
    105, 160 -> R.string.error_not_authorized
    106, 119 -> R.string.error_session_expired
    107 -> R.string.login_error_network
    108 -> R.string.error_relay_disabled
    400, 401, 404, 405, 407, 408 -> R.string.error_operation_failed
    402 -> R.string.error_dest_denied
    403 -> R.string.error_dest_not_exist
    406 -> R.string.error_no_default_destination
    409 -> R.string.error_duplicate_task
    501 -> R.string.error_invalid_url
    in 1900..1915 -> R.string.error_operation_failed
    else -> R.string.login_error_server_code
}

/** `SYNO.API.Auth` uses 400-411 with its own meanings, different from Download Station. */
@StringRes
fun authErrorRes(code: Int): Int = when (code) {
    400 -> R.string.login_error_credentials
    401 -> R.string.login_error_account_disabled
    402 -> R.string.login_error_no_permission
    403 -> R.string.login_error_otp_required
    404 -> R.string.login_error_otp_invalid
    405 -> R.string.login_error_port_invalid
    406 -> R.string.login_error_otp_enforced
    407 -> R.string.login_error_too_many_attempts
    408, 409, 410 -> R.string.login_error_password_expired
    411 -> R.string.login_error_account_locked
    498 -> R.string.login_error_blocked
    else -> dsmErrorRes(code)
}

fun authErrorMessage(code: Int): ErrorMessage {
    val res = authErrorRes(code)
    return ErrorMessage(res, code.takeIf { res == R.string.login_error_server_code })
}

/** Maps the `error_detail` of a failed Download Station task, as DS get did. */
@StringRes
fun taskErrorRes(detail: String?): Int? = when (detail?.trim()?.lowercase()) {
    "broken_link" -> R.string.task_error_broken_link
    "destination_not_exist" -> R.string.task_error_dest_not_exist
    "destination_denied" -> R.string.task_error_dest_denied
    "disk_full" -> R.string.task_error_disk_full
    "quota_reached" -> R.string.task_error_quota_reached
    "timeout" -> R.string.task_error_timeout
    "exceed_max_file_system_size" -> R.string.task_error_exceed_max_file_system_size
    "exceed_max_destination_size" -> R.string.task_error_exceed_max_destination_size
    "exceed_max_temp_size" -> R.string.task_error_exceed_max_temp_size
    "encrypted_name_too_long" -> R.string.task_error_encrypt_name_too_long
    "name_too_long" -> R.string.task_error_name_too_long
    "torrent_duplicate" -> R.string.task_error_torrent_duplicated
    "file_not_exist" -> R.string.task_error_file_not_exist
    "required_premium_account" -> R.string.task_error_require_premium_account
    "not_supported_type" -> R.string.task_error_not_support_type
    "try_it_later" -> R.string.task_error_try_it_later
    "task_encryption" -> R.string.task_error_task_encryption
    "missing_python" -> R.string.task_error_missing_python
    "private_video" -> R.string.task_error_private_video
    "ftp_encryption_not_supported_type" -> R.string.task_error_ftp_encryption
    "extract_failed",
    "extract_failed_wrong_password",
    "extract_failed_invalid_archive",
    "extract_failed_quota_reached",
    "extract_failed_disk_full",
    -> R.string.task_error_extract_failed
    "extract_failed_folder_not_exist" -> R.string.task_error_extract_failed_folder_not_exist
    "nzb_missing_article" -> R.string.task_error_nzb_missing_article
    "unknown" -> R.string.task_error_unknown
    else -> null
}
