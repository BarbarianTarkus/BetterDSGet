package dev.betterdsget.dsm.api

import kotlinx.serialization.Serializable

@Serializable
internal data class Envelope<T>(
    val success: Boolean = false,
    val data: T? = null,
    val error: SynoError? = null,
)

@Serializable
internal data class SynoError(val code: Int = 0)

/** One entry of the `SYNO.API.Info` map. */
@Serializable
data class ApiEntry(
    val path: String = "",
    val minVersion: Int = 1,
    val maxVersion: Int = 1,
)

@Serializable
internal data class LoginData(
    val sid: String? = null,
    val did: String? = null,
)

@Serializable
internal data class InfoData(
    val version: String? = null,
    val versionString: String? = null,
)
