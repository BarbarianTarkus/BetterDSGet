package dev.betterdsget.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileCodecTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `legacy single profile becomes the active entry`() {
        val legacy = """{"address":"nas:5001","secure":true,"account":"me","password":null,"deviceId":"did","sid":"sid-1"}"""

        val set = ProfileCodec.decode(json, legacy)

        assertEquals("me@nas:5001", set.active)
        assertEquals(1, set.items.size)
        assertEquals("sid-1", set.items.single().sid)
    }

    @Test
    fun `two profiles round trip with the active one kept`() {
        val set = ProfileSet(
            active = "b@nas",
            items = listOf(
                Profile(address = "nas", secure = false, account = "a"),
                Profile(address = "nas", secure = false, account = "b", sid = "sid-b"),
            ),
        )

        val decoded = ProfileCodec.decode(json, ProfileCodec.encode(json, set))

        assertEquals("b@nas", decoded.active)
        assertEquals(listOf("a@nas", "b@nas"), decoded.items.map { it.id })
        assertEquals("sid-b", decoded.items.last().sid)
    }

    @Test
    fun `garbage decodes to an empty set`() {
        val decoded = ProfileCodec.decode(json, "not json")

        assertNull(decoded.active)
        assertTrue(decoded.items.isEmpty())
    }
}
