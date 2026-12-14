package dev.betterdsget.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * A text fragment highlighted on task and RSS titles, e.g. "1080" or "HEVC".
 * [colorIndex] is a slot in the badge palette; null picks one from the text.
 */
@Serializable
data class TitleTag(
    val text: String,
    val caseSensitive: Boolean = false,
    val colorIndex: Int? = null,
)

/** Reads and writes the stored tag list, tolerating anything an older build wrote. */
internal object TitleTagCodec {

    private val json = Json { ignoreUnknownKeys = true }

    fun decode(raw: String?): List<TitleTag> {
        val tags = raw?.let { runCatching { json.decodeFromString<List<TitleTag>>(it) }.getOrNull() }
        return tags?.filter { it.text.isNotBlank() } ?: emptyList()
    }

    fun encode(tags: List<TitleTag>): String = json.encodeToString(tags)
}
