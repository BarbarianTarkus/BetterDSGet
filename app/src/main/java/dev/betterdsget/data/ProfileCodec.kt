package dev.betterdsget.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

@Serializable
internal data class ProfileSet(
    val active: String? = null,
    val items: List<Profile> = emptyList(),
)

/**
 * Reads and writes the stored profile list, including the single-profile shape
 * earlier versions wrote.
 */
internal object ProfileCodec {

    fun decode(json: Json, text: String): ProfileSet {
        val obj = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return ProfileSet()
        // A legacy single profile has no "items" key and would otherwise decode as an empty set.
        if ("items" in obj) {
            return runCatching { json.decodeFromJsonElement<ProfileSet>(obj) }.getOrDefault(ProfileSet())
        }
        val legacy = runCatching { json.decodeFromJsonElement<Profile>(obj) }.getOrNull()
            ?: return ProfileSet()
        return ProfileSet(active = legacy.id, items = listOf(legacy))
    }

    fun encode(json: Json, set: ProfileSet): String = json.encodeToString(set)
}
