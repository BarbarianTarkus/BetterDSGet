package dev.betterdsget.dsm

/** A DSM answered `success: false`; [code] is the `error.code` from the server. */
class DsmException(
    val code: Int,
    message: String = "DSM error $code",
) : Exception(message) {

    companion object {
        const val AUTH_INVALID_CREDENTIALS = 400
        const val AUTH_ACCOUNT_DISABLED = 401
        const val AUTH_NO_PERMISSION = 402
        const val AUTH_OTP_REQUIRED = 403
        const val AUTH_OTP_INVALID = 404
        const val AUTH_PORTAL_INVALID = 405
        const val AUTH_OTP_ENFORCED = 406
        const val AUTH_TOO_MANY_ATTEMPTS = 407
        const val AUTH_PASSWORD_EXPIRED = 409
        const val AUTH_MUST_CHANGE_PASSWORD = 410
        const val AUTH_ACCOUNT_LOCKED = 411

        /** DSM answers this when it blocks a sign-in outright (e.g. account protection). */
        const val AUTH_BLOCKED = 498
        const val SESSION_EXPIRED = 119
    }
}

/** The address answers DSM APIs but has no Download Station package. */
class DownloadStationMissingException : Exception("Download Station is not installed")
